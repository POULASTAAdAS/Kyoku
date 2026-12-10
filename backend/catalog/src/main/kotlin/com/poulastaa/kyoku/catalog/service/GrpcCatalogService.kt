package com.poulastaa.kyoku.catalog.service

import com.poulastaa.common.proto.CatalogInternalServiceGrpc
import com.poulastaa.common.proto.RequestGetSongsByIds
import com.poulastaa.common.proto.RequestMatchSongs
import com.poulastaa.common.proto.ResponseGetSongsByIds
import com.poulastaa.common.proto.ResponseMatchSongs
import com.poulastaa.kyoku.catalog.database.repository.SongDataSource
import com.poulastaa.kyoku.catalog.utils.toProtoSong
import io.grpc.stub.StreamObserver
import net.devh.boot.grpc.server.service.GrpcService
import org.springframework.transaction.annotation.Transactional

@GrpcService
class GrpcCatalogService(
    private val songDataSource: SongDataSource,
    private val searchService: SearchService,
) : CatalogInternalServiceGrpc.CatalogInternalServiceImplBase() {
    override fun matchSongs(
        request: RequestMatchSongs,
        responseObserver: StreamObserver<ResponseMatchSongs>,
    ) {
        val matches = searchService.matchTracks(request.tracksList)
        val response = ResponseMatchSongs.newBuilder()
            .addAllMatches(matches)
            .build()
        responseObserver.onNext(response)
        responseObserver.onCompleted()
    }

    @Transactional(readOnly = true)
    override fun getSongsByIds(
        request: RequestGetSongsByIds,
        responseObserver: StreamObserver<ResponseGetSongsByIds>,
    ) {
        val songs = if (request.songIdsList.isEmpty()) emptyList()
         else songDataSource.findAllByIdIn(request.songIdsList).map { it.toProtoSong() }


        val response = ResponseGetSongsByIds.newBuilder()
            .addAllSongs(songs)
            .build()
        responseObserver.onNext(response)
        responseObserver.onCompleted()
    }
}
