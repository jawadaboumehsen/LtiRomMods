package io.ltirom.mods

import org.ide.lti.sdk.patchmod.Partition
import org.ide.lti.sdk.patchmod.OperationsScope
import org.ide.lti.sdk.patchmod.XmlScope
import org.ide.lti.sdk.patchmod.element

// UN1CA's shared Quick Panel marquee tweak, adapted to the stock p3s layout attributes.
internal fun p3sStaticQuickPanelText() = Mod(
    displayName = "Static Quick Panel text",
    description = "Ellipsizes long Quick Settings labels, carrier names, and notification shelf buttons.",
    template = p3sMod("static-quick-panel-text") {
        operations { staticQuickPanelLayouts(samsungAndroid16 = false) }
    },
)

fun OperationsScope.staticQuickPanelLayouts(samsungAndroid16: Boolean) {
    val carrierAppearance = if (samsungAndroid16) {
        "@style/TextAppearance.Keyguard.Status.SamsungCarriers"
    } else {
        "@style/TextAppearance.StatusBar.Clock"
    }
    val carrierLocation = if (samsungAndroid16) " systemui:debugLocation=\"Keyguard\"" else ""
    val tileWeight = if (samsungAndroid16) "500" else "400"
    apkJarPatch("static-quick-panel-text", Partition.SYSTEM, STOCK_SYSTEM_UI) {
        xml("res/layout/keyguard_status_bar.xml") {
            staticLabel(
                "com.android.keyguard.CarrierText",
                "@id/keyguard_carrier_text",
                """
                <com.android.keyguard.CarrierText
                    android:textAppearance="$carrierAppearance"
                    android:textColor="?wallpaperTextColorSecondary"
                    android:ellipsize="end"
                    android:gravity="center_vertical"
                    android:id="@id/keyguard_carrier_text"
                    android:paddingTop="@dimen/status_bar_padding_top"
                    android:layout_width="match_parent"
                    android:layout_height="match_parent"
                    android:singleLine="true"
                    android:includeFontPadding="false"
                    android:layout_toStartOf="@id/system_icons_container"$carrierLocation
                    systemui:showAirplaneMode="true"
                    systemui:showMissingSim="true" />
                """.trimIndent(),
            )
        }
        xml("res/layout/sec_qs_large_tile_label.xml") {
            staticLabel(
                "TextView",
                "@id/tile_label",
                """
                <TextView
                    android:textSize="@dimen/sec_style_qs_tile_text_size"
                    android:textColor="@color/qs_tile_label"
                    android:ellipsize="end"
                    android:gravity="start"
                    android:layout_gravity="center"
                    android:id="@id/tile_label"
                    android:clickable="false"
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:fontFamily="sec"
                    android:textAlignment="viewStart"
                    android:layoutDirection="locale"
                    android:textFontWeight="600" />
                """.trimIndent(),
            )
            staticLabel(
                "com.android.systemui.util.AppLabelTextView",
                "@id/app_label",
                """
                <com.android.systemui.util.AppLabelTextView
                    android:textSize="@dimen/sec_style_qs_tile_second_text_size"
                    android:textColor="@color/qs_tile_sub_label"
                    android:ellipsize="end"
                    android:gravity="start"
                    android:layout_gravity="center"
                    android:id="@id/app_label"
                    android:visibility="gone"
                    android:clickable="false"
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:singleLine="true"
                    android:layout_below="@id/label_group"
                    android:fontFamily="sec"
                    android:layoutDirection="locale"
                    android:layout_alignStart="@id/label_group"
                    android:layout_alignEnd="@id/label_group"
                    android:textFontWeight="400" />
                """.trimIndent(),
            )
        }
        xml("res/layout/sec_qs_tile_label.xml") {
            staticLabel(
                "TextView",
                "@id/tile_label",
                """
                <TextView
                    android:textSize="@dimen/sec_qs_tile_label_text_size"
                    android:textColor="@color/qs_tile_label"
                    android:ellipsize="end"
                    android:gravity="center_horizontal"
                    android:layout_gravity="center"
                    android:id="@id/tile_label"
                    android:padding="@dimen/sec_style_qs_tile_label_padding"
                    android:clickable="false"
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:importantForAccessibility="no"
                    android:fontFamily="sec"
                    android:textFontWeight="$tileWeight" />
                """.trimIndent(),
            )
            staticLabel(
                "TextView",
                "@id/app_label",
                """
                <TextView
                    android:textSize="@dimen/sec_qs_tile_label_text_size"
                    android:textColor="@color/qs_tile_sub_label"
                    android:ellipsize="end"
                    android:gravity="center_horizontal"
                    android:layout_gravity="center"
                    android:id="@id/app_label"
                    android:padding="@dimen/sec_style_qs_tile_label_padding"
                    android:visibility="gone"
                    android:clickable="false"
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:singleLine="true"
                    android:layout_below="@id/label_group"
                    android:importantForAccessibility="no"
                    android:fontFamily="sec"
                    android:layout_alignStart="@id/label_group"
                    android:layout_alignEnd="@id/label_group"
                    android:textFontWeight="400" />
                """.trimIndent(),
            )
        }
        xml("res/layout/sec_status_bar_notification_shelf.xml") {
            staticLabel(
                "com.android.systemui.animation.view.LaunchableTextView",
                "@id/noti_setting",
                """
                <com.android.systemui.animation.view.LaunchableTextView
                    android:ellipsize="end"
                    android:id="@id/noti_setting"
                    android:visibility="visible"
                    android:layout_width="wrap_content"
                    android:layout_height="match_parent"
                    android:text="@string/noti_setting_text"
                    android:marqueeRepeatLimit="3"
                    style="@style/TextAppearance.NotificationShelf" />
                """.trimIndent(),
            )
            staticLabel(
                "com.android.systemui.animation.view.LaunchableTextView",
                "@id/clear_all",
                """
                <com.android.systemui.animation.view.LaunchableTextView
                    android:ellipsize="end"
                    android:id="@id/clear_all"
                    android:visibility="visible"
                    android:layout_width="wrap_content"
                    android:layout_height="match_parent"
                    android:text="@string/clear_all_text"
                    android:marqueeRepeatLimit="3"
                    style="@style/TextAppearance.NotificationShelf" />
                """.trimIndent(),
            )
        }
        xml("res/layout/shade_carrier.xml") {
            staticLabel(
                "com.android.systemui.statusbar.phone.SwitchableDoubleShadowTextView",
                "@id/shade_carrier_text",
                """
                <com.android.systemui.statusbar.phone.SwitchableDoubleShadowTextView
                    android:textAppearance="@style/TextAppearance.QS.Status.SamsungCarriers"
                    android:ellipsize="end"
                    android:id="@id/shade_carrier_text"
                    android:clipChildren="false"
                    android:clipToPadding="false"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:singleLine="true"
                    android:includeFontPadding="false"
                    android:layout_weight="1.0"
                    app:ambientShadowAlpha="0.0"
                    app:ambientShadowBlur="@dimen/shadow_radius"
                    app:ambientShadowOffsetX="@dimen/shadow_difference"
                    app:ambientShadowOffsetY="@dimen/shadow_difference"
                    app:keyShadowAlpha="0.2"
                    app:keyShadowBlur="@dimen/shadow_radius"
                    app:keyShadowOffsetX="@dimen/shadow_difference"
                    app:keyShadowOffsetY="@dimen/shadow_difference" />
                """.trimIndent(),
            )
        }
    }
}

private fun XmlScope.staticLabel(tag: String, id: String, fragment: String) {
    replace(element(tag, "android:id" to id, "android:ellipsize" to "marquee"), fragment)
}
