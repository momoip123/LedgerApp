package com.ledger.app.data.auth

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

/** 已登录的 Google 账号信息，仅保存在本地设置里，用于「我的」页展示 */
data class GoogleAccount(
    val email: String,
    val displayName: String,
    val avatarUrl: String
)

object GoogleAuthConfig {
    /**
     * Google Cloud「凭据」里 Web 应用类型的客户端 ID。
     * Android 端用 Credential Manager 时以 serverClientId 传入，由 Google Play 服务返回 ID Token。
     */
    const val WEB_CLIENT_ID = "187612016672-v10t6b8dqh8f522sg972j3inmfo4gp9t.apps.googleusercontent.com"
}

/**
 * Google 登录（Credential Manager 方案）。
 * 失败时抛异常，由调用方区分「用户取消」和真实错误。
 */
class GoogleSignInClient(private val context: Context) {

    suspend fun signIn(): GoogleAccount {
        val credentialManager = CredentialManager.create(context)
        val googleIdOption = GetGoogleIdOption.Builder()
            // false：允许用户手动挑选账号；true 只会列出本机已授权过的账号
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(GoogleAuthConfig.WEB_CLIENT_ID)
            // 关闭自动登录，始终弹出官方账号选择框
            .setAutoSelectEnabled(false)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        val response = credentialManager.getCredential(context = context, request = request)
        val credential = response.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data)
            return GoogleAccount(
                email = googleIdToken.id.orEmpty(),
                displayName = googleIdToken.displayName.orEmpty(),
                avatarUrl = googleIdToken.profilePictureUri?.toString().orEmpty()
            )
        }
        throw IllegalStateException("不支持的凭据类型：${credential.type}")
    }
}
