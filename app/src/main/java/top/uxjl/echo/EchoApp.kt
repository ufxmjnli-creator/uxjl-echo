package top.uxjl.echo

import android.app.Application
import top.uxjl.echo.data.NotiDatabase

class EchoApp : Application() {
    val database: NotiDatabase by lazy {
        NotiDatabase.getInstance(this)
    }
}
