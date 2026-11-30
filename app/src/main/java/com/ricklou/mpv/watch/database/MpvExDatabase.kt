package com.ricklou.mpv.watch.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.ricklou.mpv.watch.database.converters.NetworkProtocolConverter
import com.ricklou.mpv.watch.database.dao.NetworkConnectionDao
import com.ricklou.mpv.watch.database.dao.PlaybackStateDao
import com.ricklou.mpv.watch.database.dao.PlaylistDao
import com.ricklou.mpv.watch.database.dao.RecentlyPlayedDao
import com.ricklou.mpv.watch.database.dao.VideoMetadataDao
import com.ricklou.mpv.watch.database.entities.PlaybackStateEntity
import com.ricklou.mpv.watch.database.entities.PlaylistEntity
import com.ricklou.mpv.watch.database.entities.PlaylistItemEntity
import com.ricklou.mpv.watch.database.entities.RecentlyPlayedEntity
import com.ricklou.mpv.watch.database.entities.VideoMetadataEntity
import com.ricklou.mpv.watch.domain.network.NetworkConnection

@Database(
  entities = [
    PlaybackStateEntity::class,
    RecentlyPlayedEntity::class,
    VideoMetadataEntity::class,
    NetworkConnection::class,
    PlaylistEntity::class,
    PlaylistItemEntity::class,
  ],
  version = 8,
  exportSchema = true,
)
@TypeConverters(NetworkProtocolConverter::class)
abstract class MpvExDatabase : RoomDatabase() {
  abstract fun videoDataDao(): PlaybackStateDao

  abstract fun recentlyPlayedDao(): RecentlyPlayedDao

  abstract fun videoMetadataDao(): VideoMetadataDao

  abstract fun networkConnectionDao(): NetworkConnectionDao

  abstract fun playlistDao(): PlaylistDao
}
