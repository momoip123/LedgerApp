package com.ledger.app.data.drive

import android.app.Activity
import android.content.IntentSender
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** 可见目录：只管理本 App 创建的文件（Pro 导出上传用） */
const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"
/** 隐藏目录：旧账本备份继续沿用 */
const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"

sealed interface DriveAuthResult {
    data class Success(val accessToken: String) : DriveAuthResult
    /** 首次授权需要用户在系统弹窗里点「允许」 */
    data class NeedsConsent(val intentSender: IntentSender) : DriveAuthResult
    data class Failure(val message: String) : DriveAuthResult
}

/**
 * Drive 授权：AuthorizationClient 会复用系统里已登录的 Google 账号。
 * 已经授权过时不会弹窗，直接返回 access token。
 */
class DriveAuthClient(private val activity: Activity) {

    suspend fun authorize(): DriveAuthResult = try {
        val client = Identity.getAuthorizationClient(activity)
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(DRIVE_FILE_SCOPE), Scope(DRIVE_APPDATA_SCOPE)))
            .build()
        val result = client.authorize(request).awaitTask()
        when {
            result.hasResolution() -> {
                val pending = result.pendingIntent
                if (pending == null) DriveAuthResult.Failure("授权被取消")
                else DriveAuthResult.NeedsConsent(pending.intentSender)
            }
            !result.accessToken.isNullOrBlank() -> DriveAuthResult.Success(result.accessToken!!)
            else -> DriveAuthResult.Failure("Google 未返回访问令牌")
        }
    } catch (error: Throwable) {
        // 连 NoClassDefFoundError / NPE 都兜住，避免授权链路把 App 带崩
        DriveAuthResult.Failure("${error.javaClass.name}: ${error.message ?: "(no message)"}")
    }
}

internal suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { if (cont.isActive) cont.resume(it) }
    addOnFailureListener { if (cont.isActive) cont.resumeWithException(it) }
    addOnCanceledListener { if (cont.isActive) cont.cancel() }
}
