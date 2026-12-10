package com.poulastaa.kyoku.catalog.service

import co.elastic.clients.elasticsearch.ElasticsearchClient
import co.elastic.clients.elasticsearch._types.FieldValue
import co.elastic.clients.elasticsearch._types.SortOrder
import com.poulastaa.common.proto.Match
import com.poulastaa.common.proto.Track
import com.poulastaa.common.response.PageResponse
import com.poulastaa.kyoku.catalog.model.response.ResponseArtist
import com.poulastaa.kyoku.catalog.model.response.ResponseArtistSummary
import com.poulastaa.kyoku.catalog.model.response.ResponseSong
import com.poulastaa.kyoku.catalog.utils.DebugUtils
import org.springframework.stereotype.Service

@Service
class SearchService(
    private val esClient: ElasticsearchClient,
) {
    fun searchSongs(
        query: String,
        page: Int,
        size: Int,
    ): PageResponse<ResponseSong> {
        val safePage = page.coerceAtLeast(0)
        val safeSize = size.coerceIn(1, 50)

        val response = esClient.search({ s ->
            s.index(SONG_INDEX)
                .from(safePage * safeSize)
                .size(safeSize)
                .query { q ->
                    q.multiMatch { mm ->
                        mm.query(query)
                            .fields("title^3", "artists^2", "album")
                            .fuzziness("AUTO")
                    }
                }
        }, Map::class.java)

        val items = response.hits().hits().mapNotNull { hit ->
            val src = hit.source() ?: return@mapNotNull null
            val id = (src["id"] as? Number)?.toLong() ?: return@mapNotNull null
            ResponseSong(
                id = id,
                title = src["title"]?.toString() ?: "",
                poster = src["poster"]?.toString(),
                releaseYear = (src["release_year"] as? Number)?.toInt() ?: 0,
                composer = src["composer"]?.toString(),
                popularity = (src["popularity"] as? Number)?.toLong() ?: 0L,
                artists = (src["artists"] as? List<*>)?.mapIndexed { idx, name ->
                    ResponseArtistSummary(id = idx.toLong(), name = name.toString())
                } ?: emptyList(),
            )
        }

        val total = response.hits().total()?.value() ?: items.size.toLong()
        val hasMore = (safePage + 1).toLong() * safeSize < total
        return PageResponse(
            items = items,
            nextCursor = if (hasMore) (safePage + 1).toString() else null,
            hasMore = hasMore,
        )
    }

    fun searchArtists(
        query: String?,
        countryCode: String?,
        excludeNames: List<String>,
        page: Int,
        size: Int,
    ): PageResponse<ResponseArtist> {
        val safePage = page.coerceAtLeast(0)
        val safeSize = size.coerceIn(1, 50)

        val response = esClient.search({ s ->
            s.index(ARTIST_INDEX)
                .from(safePage * safeSize)
                .size(safeSize)
                .query { q ->
                    q.bool { b ->
                        if (!query.isNullOrBlank()) b.must { m ->
                            m.match { mt -> mt.field("name").query(query).fuzziness("AUTO") }
                        }

                        if (!countryCode.isNullOrBlank()) b.filter { f ->
                            f.term { t -> t.field("country_code.keyword").value(countryCode.uppercase()) }
                        }

                        // Filter excludeList on name.keyword (fixes exact-name exclusion bug)
                        if (excludeNames.isNotEmpty()) b.mustNot { mn ->
                            mn.terms { t ->
                                t.field("name.keyword")
                                    .terms { tv -> tv.value(excludeNames.map { FieldValue.of(it) }) }
                            }
                        }

                        b
                    }
                }
                .sort { sort -> sort.field { f -> f.field("followers").order(SortOrder.Desc) } }
        }, Map::class.java)

        val items = response.hits().hits().mapNotNull { hit ->
            val src = hit.source() ?: return@mapNotNull null
            val id = (src["id"] as? Number)?.toLong() ?: return@mapNotNull null
            ResponseArtist(
                id = id,
                name = src["name"]?.toString() ?: "",
                coverImage = src["cover_image"]?.toString(), // nullable cover preserved
                followers = (src["followers"] as? Number)?.toLong() ?: 0L,
            )
        }

        val total = response.hits().total()?.value() ?: items.size.toLong()
        val hasMore = (safePage + 1).toLong() * safeSize < total
        return PageResponse(
            items = items,
            nextCursor = if (hasMore) (safePage + 1).toString() else null,
            hasMore = hasMore,
        )
    }

    fun matchTracks(tracks: List<Track>): List<Match> = tracks.mapNotNull { track ->
        try {
            val response = esClient.search({ s ->
                s.index(SONG_INDEX)
                    .size(1)
                    .query { q ->
                        q.bool { b ->
                            b.must { m ->
                                m.match { mt -> mt.field("title").query(track.title).fuzziness("AUTO") }
                            }
                            if (track.artistsList.isNotEmpty()) b.should { sh ->
                                sh.match { mt ->
                                    mt.field("artists").query(track.artistsList.joinToString(" ")).fuzziness("AUTO")
                                }
                            }

                            b
                        }
                    }
            }, Map::class.java)

            val topHit = response.hits().hits().firstOrNull() ?: return@mapNotNull null
            val songId = (topHit.source()?.get("id") as? Number)?.toLong() ?: return@mapNotNull null
            val score = topHit.score()?.toFloat() ?: 0f

            Match.newBuilder()
                .setPosition(track.position)
                .setSongId(songId)
                .setScore(score)
                .build()
        } catch (ex: Exception) {
            DebugUtils.w("Failed to match track '${track.title}': ${ex.message}")
            null
        }
    }

    private companion object {
        const val SONG_INDEX = "songs"
        const val ARTIST_INDEX = "artists"
    }
}
