package com.haarismod.lockit.data

import com.haarismod.lockit.BuildConfig
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.ExternalAuthAction
import io.github.jan.supabase.auth.FlowType

object SupabaseClient {
    val client = createSupabaseClient(
        supabaseUrl = BuildConfig.SUPABASE_URL,
        supabaseKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY
    ) {
        install(Auth) {
            host = "login-callback"
            scheme = "com.haarismod.lockit"
            flowType = FlowType.PKCE
            defaultExternalAuthAction = ExternalAuthAction.CustomTabs()
        }
    }
}
