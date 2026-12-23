package components

import androidx.compose.runtime.Composable
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.CoreFoundation.CFRelease
import platform.SystemConfiguration.SCNetworkReachabilityCreateWithName
import platform.SystemConfiguration.SCNetworkReachabilityFlagsVar
import platform.SystemConfiguration.SCNetworkReachabilityGetFlags
import platform.SystemConfiguration.kSCNetworkReachabilityFlagsIsWWAN

@Composable
actual fun rememberIsMetered(): () -> Boolean = ::isOnMobileData

@OptIn(ExperimentalForeignApi::class)
private fun isOnMobileData(): Boolean = memScoped {
    val site = SCNetworkReachabilityCreateWithName(null, "psnprofiles.com") ?: return false
    val flags = alloc<SCNetworkReachabilityFlagsVar>()
    val isKnown = SCNetworkReachabilityGetFlags(site, flags.ptr)
    CFRelease(site)
    isKnown && flags.value and kSCNetworkReachabilityFlagsIsWWAN != 0u
}
