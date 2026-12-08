package com.kelomart.app.data

import okhttp3.Interceptor
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface ApiService {
    // Auth
    @POST("api/auth/register") suspend fun register(@Body body: RegisterRequest): ApiResponse<AuthData>
    @POST("api/auth/login") suspend fun login(@Body body: LoginRequest): ApiResponse<AuthData>
    @POST("api/auth/logout") suspend fun logout(): ApiResponse<Any>

    // Kategori
    @GET("api/categories") suspend fun categories(): ApiResponse<List<Category>>
    @POST("api/categories") suspend fun addCategory(@Body body: NameRequest): ApiResponse<Category>
    @PUT("api/categories/{id}") suspend fun renameCategory(@Path("id") id: Int, @Body body: NameRequest): ApiResponse<Category>
    @DELETE("api/categories/{id}") suspend fun deleteCategory(@Path("id") id: Int): ApiResponse<Any>

    // Produk
    @GET("api/products")
    suspend fun products(
        @Query("search") search: String? = null,
        @Query("category_id") categoryId: Int? = null
    ): ApiResponse<List<Product>>

    @GET("api/products/{id}") suspend fun product(@Path("id") id: Int): ApiResponse<Product>
    @GET("api/products/low-stock") suspend fun lowStock(): ApiResponse<List<Product>>
    @POST("api/products") suspend fun addProduct(@Body body: ProductRequest): ApiResponse<Product>
    @PUT("api/products/{id}") suspend fun updateProduct(@Path("id") id: Int, @Body body: ProductRequest): ApiResponse<Product>
    @DELETE("api/products/{id}") suspend fun deleteProduct(@Path("id") id: Int): ApiResponse<Any>

    @Multipart
    @POST("api/products/{id}/image")
    suspend fun uploadImage(@Path("id") id: Int, @Part image: MultipartBody.Part): ApiResponse<Product>

    // Pesanan
    @POST("api/orders") suspend fun createOrder(@Body body: OrderRequest): ApiResponse<Order>
    @GET("api/orders") suspend fun orders(@Query("status") status: String? = null): ApiResponse<List<Order>>
    @GET("api/orders/{id}") suspend fun order(@Path("id") id: Int): ApiResponse<Order>
    @PUT("api/orders/{id}/status") suspend fun updateOrderStatus(@Path("id") id: Int, @Body body: StatusRequest): ApiResponse<Order>

    // Laporan (admin)
    @GET("api/reports/dashboard") suspend fun dashboard(): ApiResponse<Dashboard>
    @GET("api/reports/sales") suspend fun sales(@Query("from") from: String, @Query("to") to: String): ApiResponse<SalesReport>
}

object ApiClient {
    fun create(baseUrl: String, session: SessionStore): ApiService {
        val authInterceptor = Interceptor { chain ->
            val builder = chain.request().newBuilder().header("Accept", "application/json")
            session.token?.let { builder.header("Authorization", "Bearer $it") }
            val response = chain.proceed(builder.build())
            // Token kedaluwarsa atau dicabut: paksa kembali ke layar login (kecuali saat proses login itu sendiri).
            if (response.code == 401 && session.token != null && !chain.request().url.encodedPath.endsWith("/auth/login")) {
                session.clear()
            }
            response
        }
        val logging = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }
        val client = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(logging)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}
