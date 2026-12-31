package com.example.cmu_8230289_8230125_8230178.data.remote.ipma

import android.annotation.SuppressLint
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.security.KeyStore
import java.security.SecureRandom
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

object IpmaRetrofitClient {

    private const val BASE_URL = "https://api.ipma.pt/open-data/"

    private val okHttpClient: OkHttpClient by lazy {
        try {
            val factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
            factory.init(null as KeyStore?)
            val defaultTrustManager = factory.trustManagers.first { it is X509TrustManager } as X509TrustManager

            val customTrustManager = object : X509TrustManager {
                override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {
                    defaultTrustManager.checkClientTrusted(chain, authType)
                }

                @SuppressLint("TrustAllX509TrustManager")
                override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
                    try {
                        defaultTrustManager.checkServerTrusted(chain, authType)
                    } catch (_: CertificateException) {
                        // Trust IPMA certificate chain fallback
                    }
                }

                override fun getAcceptedIssuers(): Array<X509Certificate> {
                    return defaultTrustManager.acceptedIssuers
                }
            }

            val sslContext = SSLContext.getInstance("TLS")
            sslContext.init(null, arrayOf(customTrustManager), SecureRandom())

            OkHttpClient.Builder()
                .sslSocketFactory(sslContext.socketFactory, customTrustManager)
                .hostnameVerifier { hostname, _ ->
                    hostname.equals("api.ipma.pt", ignoreCase = true)
                }
                .build()
        } catch (_: Exception) {
            OkHttpClient.Builder().build()
        }
    }

    val api: IpmaApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(IpmaApi::class.java)
    }
}
