db = db.getSiblingDB('library_db');

const uuidPattern = "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$";

db.createCollection('playlists', {
    validator: {
        $jsonSchema: {
            bsonType: "object",
            required: ["userId", "name", "songIds"],
            properties: {
                userId: {
                    bsonType: "string",
                    pattern: uuidPattern,
                    description: "User ID must be a UUID string and is required"
                },
                name: {
                    bsonType: "string",
                    description: "Playlist name is required"
                },
                description: {
                    bsonType: ["string", "null"],
                    description: "Optional playlist description"
                },
                coverImage: {
                    bsonType: ["string", "null"],
                    description: "Optional playlist cover image URL"
                },
                isPublic: {
                    bsonType: "bool",
                    description: "Whether the playlist is public"
                },
                songIds: {
                    bsonType: "array",
                    items: {
                        bsonType: ["long", "int"]
                    },
                    description: "Ordered array of catalog song IDs"
                },
                spotifyPlaylistId: {
                    bsonType: ["string", "null"],
                    description: "Optional Spotify playlist ID for imported playlists"
                },
                createdAt: {
                    bsonType: "date",
                    description: "Timestamp when the playlist was created"
                },
                updatedAt: {
                    bsonType: "date",
                    description: "Timestamp when the playlist was last updated"
                }
            }
        }
    }
});

db.createCollection('user_library', {
    validator: {
        $jsonSchema: {
            bsonType: "object",
            required: ["userId"],
            properties: {
                userId: {
                    bsonType: "string",
                    pattern: uuidPattern,
                    description: "User ID must be a UUID string and is required"
                },
                likedSongIds: {
                    bsonType: "array",
                    items: {
                        bsonType: ["long", "int"]
                    },
                    description: "Array of liked song IDs"
                },
                followedArtistIds: {
                    bsonType: "array",
                    items: {
                        bsonType: ["long", "int"]
                    },
                    description: "Array of followed artist IDs"
                },
                savedAlbumIds: {
                    bsonType: "array",
                    items: {
                        bsonType: ["long", "int"]
                    },
                    description: "Array of saved album IDs"
                },
                genreIds: {
                    bsonType: "array",
                    items: {
                        bsonType: "int"
                    },
                    description: "Array of preferred genre IDs"
                },
                createdAt: {
                    bsonType: "date",
                    description: "Timestamp when the record was created"
                },
                updatedAt: {
                    bsonType: "date",
                    description: "Timestamp when the record was last updated"
                }
            }
        }
    }
});

db.createCollection('play_history', {
    validator: {
        $jsonSchema: {
            bsonType: "object",
            required: ["userId", "songId", "playedAt"],
            properties: {
                userId: {
                    bsonType: "string",
                    pattern: uuidPattern,
                    description: "User ID must be a UUID string and is required"
                },
                songId: {
                    bsonType: ["long", "int"],
                    description: "Catalog song ID"
                },
                playedAt: {
                    bsonType: "date",
                    description: "Timestamp when the song was played"
                },
                durationPlayedMs: {
                    bsonType: ["long", "int", "null"],
                    description: "Optional playback duration in milliseconds"
                }
            }
        }
    }
});

db.playlists.createIndex({ "userId": 1 });
db.playlists.createIndex(
    { "userId": 1, "spotifyPlaylistId": 1 },
    {
        unique: true,
        partialFilterExpression: { "spotifyPlaylistId": { $type: "string" } }
    }
);
db.user_library.createIndex({ "userId": 1 }, { unique: true });
db.play_history.createIndex({ "userId": 1, "playedAt": -1 });

print('library_db initialized successfully');
