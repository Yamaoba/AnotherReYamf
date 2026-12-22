package com.mja.reyamf.manager.services

import android.content.Context

import android.content.Intent
import android.service.quicksettings.TileService
import com.mja.reyamf.manager.applist.AppListWindow

class QSNewWindowService : TileService() {
    override fun onClick() {
        super.onClick()
        if (getSharedPreferences("${packageName}_preferences", Context.MODE_PRIVATE).getBoolean("useAppList", true)) {
            YAMFManagerProxy.collapseStatusBarPanel()
            startService(Intent(this, AppListWindow::class.java))
        }
        else YAMFManagerProxy.createWindow()
    }
}