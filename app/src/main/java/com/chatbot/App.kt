package com.chatbot

import android.app.Application
import com.chatbot.util.ConnectivityMonitor
import com.chatbot.util.WebSocketService

class App : Application() {
    
    companion object {
        lateinit var appContext: android.content.Context
        lateinit var connectivityMonitor: ConnectivityMonitor
        val webSocketService by lazy { WebSocketService() }
    }

    override fun onCreate() {
        appContext = applicationContext
        
        connectivityMonitor = ConnectivityMonitor(appContext)
        connectivityMonitor.register()
        
        val service = webSocketService
        
    }

    override fun onTerminate() {
        super.onTerminate()
        connectivityMonitor.unregister()
    }
}