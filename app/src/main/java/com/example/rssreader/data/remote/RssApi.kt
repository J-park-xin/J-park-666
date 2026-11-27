package com.example.rssreader.data.remote

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.simplexml.SimpleXmlConverterFactory
import retrofit2.http.GET
import retrofit2.http.Url
import java.util.concurrent.TimeUnit

/**
 * Retrofit 接口：@Url 允许直接传入完整 RSS 地址，因此 baseUrl 只是一个占位值。
 */
interface RssApi {

    @GET
    suspend fun getFeed(@Url url: String): RssFeed
}

object RssApiFactory {

    private const val PLACEHOLDER_BASE_URL = "https://example.com/"

    fun create(): RssApi {
        // 网络日志：只打印请求行/状态行，避免泄漏正文
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }

        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .addInterceptor { chain ->
                // 部分站点会校验 UA / Accept，这里模拟普通浏览器请求
                val request = chain.request().newBuilder()
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android) RssReaderCourse/1.0")
                    .header("Accept", "application/rss+xml, application/xml, text/xml, */*")
                    .build()
                chain.proceed(request)
            }
            .addInterceptor(logging)
            .build()

        return Retrofit.Builder()
            .baseUrl(PLACEHOLDER_BASE_URL)
            .client(client)
            // createNonStrict：忽略 RSS 中未映射的扩展节点，兼容性更好
            .addConverterFactory(SimpleXmlConverterFactory.createNonStrict())
            .build()
            .create(RssApi::class.java)
    }
}
