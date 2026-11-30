package com.ricklou.mpv.watch.ui.browser.networkstreaming.clients

import com.ricklou.mpv.watch.domain.network.NetworkConnection
import com.ricklou.mpv.watch.domain.network.NetworkProtocol

object NetworkClientFactory {
  fun createClient(connection: NetworkConnection): NetworkClient =
    when (connection.protocol) {
      NetworkProtocol.SMB -> SmbClient(connection)
      NetworkProtocol.FTP -> FtpClient(connection)
      NetworkProtocol.WEBDAV -> WebDavClient(connection)
    }
}
