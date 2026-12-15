package com.kelomart.app.data

import com.google.gson.JsonParser
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import java.io.IOException

/** Error dari server atau jaringan, siap ditampilkan ke pengguna. */
class ApiException(
    message: String,
    val fieldErrors: Map<String, String> = emptyMap(),
    val statusCode: Int = 0
) : Exception(message)

class Repository(private val api: ApiService, private val session: SessionStore) {

    // ---------- Pembungkus pemanggilan API ----------

    private suspend fun <T : Any> call(block: suspend () -> ApiResponse<T>): Result<T> = try {
        val r = block()
        val data = r.data
        if (r.success && data != null) Result.success(data) else Result.failure(ApiException(r.message))
    } catch (e: HttpException) {
        Result.failure(parseHttpError(e))
    } catch (e: IOException) {
        Result.failure(ApiException("Tidak dapat terhubung ke server. Periksa koneksi internet dan alamat server."))
    } catch (e: Exception) {
        Result.failure(ApiException(e.message ?: "Terjadi kesalahan tidak terduga"))
    }

    private suspend fun callUnit(block: suspend () -> ApiResponse<*>): Result<Unit> = try {
        val r = block()
        if (r.success) Result.success(Unit) else Result.failure(ApiException(r.message))
    } catch (e: HttpException) {
        Result.failure(parseHttpError(e))
    } catch (e: IOException) {
        Result.failure(ApiException("Tidak dapat terhubung ke server. Periksa koneksi internet dan alamat server."))
    } catch (e: Exception) {
        Result.failure(ApiException(e.message ?: "Terjadi kesalahan tidak terduga"))
    }

    private fun parseHttpError(e: HttpException): ApiException {
        val raw = try { e.response()?.errorBody()?.string() } catch (_: Exception) { null }
        return try {
            val obj = JsonParser.parseString(raw).asJsonObject
            val message = obj.get("message")?.takeIf { !it.isJsonNull }?.asString ?: "Terjadi kesalahan (${e.code()})"
            val fields = mutableMapOf<String, String>()
            val data = obj.get("data")
            if (data != null && data.isJsonObject) {
                data.asJsonObject.entrySet().forEach { (k, v) -> if (v.isJsonPrimitive) fields[k] = v.asString }
            }
            ApiException(message, fields, e.code())
        } catch (_: Exception) {
            ApiException("Terjadi kesalahan pada server (${e.code()})", statusCode = e.code())
        }
    }

    // ---------- Auth, Profil & PIN ----------

    suspend fun login(email: String, password: String) =
        call { api.login(LoginRequest(email.trim(), password)) }.onSuccess { session.save(it.token, it.user) }

    suspend fun register(name: String, email: String, password: String) =
        call { api.register(RegisterRequest(name.trim(), email.trim(), password)) }.onSuccess { session.save(it.token, it.user) }

    suspend fun googleLogin(idToken: String) =
        call { api.googleLogin(GoogleLoginRequest(idToken)) }.onSuccess { session.save(it.token, it.user) }

    suspend fun refreshMe() =
        call { api.me() }.onSuccess { session.updateUser(it) }

    suspend fun updateProfile(name: String, phone: String, address: String?) =
        call {
            api.updateProfile(
                ProfileRequest(
                    name = name.trim(),
                    phone = phone.trim(),
                    address = address?.trim()?.ifEmpty { null }
                )
            )
        }.onSuccess { session.updateUser(it) }

    suspend fun uploadAvatar(bytes: ByteArray, mime: String): Result<User> {
        val ext = when (mime) { "image/png" -> "png"; "image/webp" -> "webp"; else -> "jpg" }
        val body = bytes.toRequestBody(mime.toMediaType())
        val part = MultipartBody.Part.createFormData("avatar", "avatar.$ext", body)
        return call { api.uploadAvatar(part) }.onSuccess { session.updateUser(it) }
    }

    suspend fun updatePin(pin: String, currentPin: String? = null) =
        call { api.updatePin(PinUpdateRequest(pin = pin, currentPin = currentPin)) }
            .onSuccess { session.updateUser(it) }

    suspend fun resetPinWithPassword(newPin: String, password: String) =
        call { api.resetPin(PinResetRequest(newPin = newPin, password = password)) }
            .onSuccess { session.updateUser(it) }

    suspend fun resetPinWithGoogle(newPin: String, idToken: String) =
        call { api.resetPin(PinResetRequest(newPin = newPin, idToken = idToken)) }
            .onSuccess { session.updateUser(it) }

    suspend fun logout() {
        callUnit { api.logout() } // jika gagal pun sesi lokal tetap dihapus
        session.clear()
    }

    // ---------- Katalog ----------

    suspend fun categories() = call { api.categories() }
    suspend fun addCategory(name: String) = call { api.addCategory(NameRequest(name.trim())) }
    suspend fun renameCategory(id: Int, name: String) = call { api.renameCategory(id, NameRequest(name.trim())) }
    suspend fun deleteCategory(id: Int) = callUnit { api.deleteCategory(id) }

    suspend fun products(search: String?, categoryId: Int?) =
        call { api.products(search?.trim()?.ifEmpty { null }, categoryId) }

    suspend fun bestSelling(limit: Int = 6) = call { api.bestSelling(limit) }
    suspend fun product(id: Int) = call { api.product(id) }
    suspend fun lowStock() = call { api.lowStock() }
    suspend fun addProduct(req: ProductRequest) = call { api.addProduct(req) }
    suspend fun updateProduct(id: Int, req: ProductRequest) = call { api.updateProduct(id, req) }
    suspend fun deleteProduct(id: Int) = callUnit { api.deleteProduct(id) }

    suspend fun uploadImage(productId: Int, bytes: ByteArray, mime: String): Result<Product> {
        val ext = when (mime) { "image/png" -> "png"; "image/webp" -> "webp"; else -> "jpg" }
        val body = bytes.toRequestBody(mime.toMediaType())
        val part = MultipartBody.Part.createFormData("image", "product.$ext", body)
        return call { api.uploadImage(productId, part) }
    }

    // ---------- Pesanan & Pembayaran ----------

    suspend fun createOrder(req: OrderRequest) = call { api.createOrder(req) }
    suspend fun orders(status: String? = null) = call { api.orders(status) }
    suspend fun order(id: Int) = call { api.order(id) }
    suspend fun updateOrderStatus(id: Int, status: String, pin: String? = null) =
        call { api.updateOrderStatus(id, StatusRequest(status, pin)) }
    suspend fun syncPayment(id: Int) = call { api.syncPayment(id) }
    suspend fun simulatePayment(id: Int, result: String, channel: String?) =
        call { api.simulatePayment(id, PaySimulateRequest(result, channel)) }

    // ---------- Notifikasi ----------

    suspend fun notifications(limit: Int = 50) = call { api.notifications(limit) }
    suspend fun markNotificationRead(id: Int) = callUnit { api.markNotificationRead(id) }
    suspend fun markAllNotificationsRead() = callUnit { api.markAllNotificationsRead() }

    // ---------- Laporan ----------

    suspend fun dashboard() = call { api.dashboard() }
    suspend fun sales(from: String, to: String) = call { api.sales(from, to) }
}
