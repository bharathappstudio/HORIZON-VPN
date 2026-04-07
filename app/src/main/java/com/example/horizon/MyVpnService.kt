package com.example.horizon

import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor
import android.util.Log

class MyVpnService : VpnService() {

    private var vpnInterface: ParcelFileDescriptor? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_DISCONNECT) {
            disconnect()
            return START_NOT_STICKY
        }
        
        val dns1 = intent?.getStringExtra("dns1") ?: "94.140.14.14"
        val dns2 = intent?.getStringExtra("dns2") ?: "94.140.15.15"
        
        establishVpn(dns1, dns2)
        return START_STICKY
    }

    private fun establishVpn(dns1: String, dns2: String) {
        try {
            // Close old interface if it exists
            vpnInterface?.close()
            
            val builder = Builder()
            builder.setSession("HorizonVPN")
            builder.addAddress("10.0.0.2", 24)
            builder.addDnsServer(dns1)
            builder.addDnsServer(dns2)
            
            // To show the VPN key icon, we must establish the interface
            vpnInterface = builder.establish()
            Log.d("MyVpnService", "VPN Established with DNS: $dns1, $dns2")
        } catch (e: Exception) {
            Log.e("MyVpnService", "Failed to establish VPN", e)
        }
    }

    private fun disconnect() {
        vpnInterface?.close()
        vpnInterface = null
        stopSelf()
        Log.d("MyVpnService", "VPN Disconnected")
    }

    override fun onDestroy() {
        disconnect()
        super.onDestroy()
    }

    companion object {
        const val ACTION_DISCONNECT = "com.example.horizon.STOP"
    }
}
