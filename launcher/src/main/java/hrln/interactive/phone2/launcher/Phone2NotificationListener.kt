package hrln.interactive.phone2.launcher

import android.service.notification.NotificationListenerService

/**
 * phone2's notification listener, so onboarding can ask for notification access
 * (design/specs/onboarding.md › Permissions). It doesn't read anything yet: Unread still uses
 * [SampleNotifications] until this feeds a real NotificationSource.
 */
class Phone2NotificationListener : NotificationListenerService()
