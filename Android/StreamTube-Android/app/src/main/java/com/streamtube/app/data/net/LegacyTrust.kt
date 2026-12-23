package com.streamtube.app.data.net

import android.content.Context
import android.os.Build
import android.util.Log
import com.streamtube.app.R
import java.security.KeyStore
import java.security.cert.CertificateFactory
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

/**
 * Android 6 stopped getting root certificates in 2015-2016, so it rejects sites whose certificates
 * come from newer authorities (Let's Encrypt, Google Trust Services, Sectigo's current roots).
 * This trusts the system's own roots plus those, bundled in res/raw/extra_roots.pem. Certificates
 * the user or another app added stay untrusted, and hostnames and chains are checked as usual.
 */
class LegacyTrust private constructor(val socketFactory: SSLSocketFactory, val manager: X509TrustManager) {
    companion object {
        /** Null on Android 8 and newer, or if the system's roots can't be read: the platform's defaults apply. */
        fun create(context: Context): LegacyTrust? {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) return null
            return runCatching {
                val roots = KeyStore.getInstance(KeyStore.getDefaultType()).apply { load(null, null) }
                val system = KeyStore.getInstance("AndroidCAStore").apply { load(null, null) }
                for (alias in system.aliases()) if (alias.startsWith("system:")) roots.setCertificateEntry(alias, system.getCertificate(alias))
                check(roots.size() > 0) { "No system roots" }
                context.resources.openRawResource(R.raw.extra_roots).use { input ->
                    CertificateFactory.getInstance("X.509").generateCertificates(input).forEachIndexed { i, cert -> roots.setCertificateEntry("extra:$i", cert) }
                }
                val factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm()).apply { init(roots) }
                val manager = factory.trustManagers.filterIsInstance<X509TrustManager>().single()
                val ssl = SSLContext.getInstance("TLS").apply { init(null, arrayOf(manager), null) }
                LegacyTrust(ssl.socketFactory, manager)
            }.onFailure { Log.w("LegacyTrust", "Using the platform's roots only", it) }.getOrNull()
        }
    }
}
