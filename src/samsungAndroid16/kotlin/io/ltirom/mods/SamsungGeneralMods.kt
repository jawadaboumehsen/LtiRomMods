package io.ltirom.mods

import org.ide.lti.core.model.plugin.FileMetadata
import org.ide.lti.sdk.patchmod.Partition
import org.ide.lti.sdk.patchmod.addSmali
import org.ide.lti.sdk.patchmod.literal
import java.io.File

private val SYSTEM_FILE_METADATA = FileMetadata(uid = 0, gid = 0, mode = "0644", label = "u:object_r:system_file:s0")
private val SYSTEM_EXEC_METADATA = FileMetadata(uid = 0, gid = 2000, mode = "0755", label = "u:object_r:system_file:s0")

/** UN1CA general Samsung Android 16 functional mods (`unica/mods`) scoped to SSI `essi`. */
internal fun samsungGeneralMods(files: File): List<Mod> = listOf(
    blocklistMod(),
    cscHooksAndSecureFolderMod(files),
    daagentMod(),
    deknoxKnoxGuardMod(),
    gamesPropsMod(files),
    hmaSamsungMod(files),
    keyboxMod(files),
    knoxPatchMod(files),
    monotypeMod(),
    pifSamsungMod(files),
    pinConfirmMod(),
    propHideSamsungMod(),
    samsungPropsAndFloatingHooksMod(files),
    settingsTweaksMod(),
    tweaksExtraMod(),
    bootSoundRcMod(),
)

private fun blocklistMod() = samsungGeneralMod(
    id = "blocklist",
    title = "Custom package installation blocklist",
    description = "Replaces Samsung's retail LDU app blocklist with UN1CA's custom /system/etc/unica_blocklist.xml.",
    assets = mapOf("assets/unica_blocklist.xml" to "assets/samsung/etc/unica_blocklist.xml"),
) {
    delete("delete-ldu-blocklist", Partition.SYSTEM, "system/etc/ldu_blocklist.xml")
    copy("copy-unica-blocklist", "assets/unica_blocklist.xml", Partition.SYSTEM, "system/etc/unica_blocklist.xml", metadata = SYSTEM_FILE_METADATA)
    apkJarPatch("services-custom-blocklist", Partition.SYSTEM, "system/framework/services.jar") {
        change("smali_classes2/com/samsung/android/server/pm/install/PackageBlockListPolicy.smali") {
            replace(
                ".field public static sLduBlocklist:Ljava/util/HashSet;",
                ".field public static sBlocklist:Ljava/util/HashSet;",
            )
        }
        method(
            "Lcom/android/server/pm/InstallPackageHelper;",
            "scanInstallPackages(Ljava/util/List;Ljava/util/Map;Ljava/util/Map;Ljava/util/Map;)Z",
        ) {
            replace(
                """
                sget-object v1, Lcom/samsung/android/server/pm/install/PackageBlockListPolicy;->sIsRduDevice:Ljava/util/concurrent/atomic/AtomicBoolean;

                invoke-virtual {v1}, Ljava/util/concurrent/atomic/AtomicBoolean;->get()Z

                move-result v1
                """.trimIndent(),
                "const/4 v1, 0x1",
            )
            replace(
                """
                sget-object v1, Lcom/samsung/android/server/pm/install/PackageBlockListPolicy;->sLduBlocklist:Ljava/util/HashSet;

                if-nez v1, :cond_5
                """.trimIndent(),
                """
                sget-object v1, Lcom/samsung/android/server/pm/install/PackageBlockListPolicy;->sBlocklist:Ljava/util/HashSet;

                if-nez v1, :cond_5
                """.trimIndent(),
            )
            replace(
                """
                sget-object v1, Lcom/samsung/android/server/pm/install/PackageBlockListPolicy;->sLduBlocklist:Ljava/util/HashSet;

                invoke-virtual {v1, v15}, Ljava/util/HashSet;->contains(Ljava/lang/Object;)Z
                """.trimIndent(),
                """
                sget-object v1, Lcom/samsung/android/server/pm/install/PackageBlockListPolicy;->sBlocklist:Ljava/util/HashSet;

                invoke-virtual {v1, v15}, Ljava/util/HashSet;->contains(Ljava/lang/Object;)Z
                """.trimIndent(),
            )
            replace(
                "const-string v1, \"/system/etc/ldu_blocklist.xml\"",
                "const-string v1, \"/system/etc/unica_blocklist.xml\"",
            )
            replace(
                "sput-object v2, Lcom/samsung/android/server/pm/install/PackageBlockListPolicy;->sLduBlocklist:Ljava/util/HashSet;",
                "sput-object v2, Lcom/samsung/android/server/pm/install/PackageBlockListPolicy;->sBlocklist:Ljava/util/HashSet;",
            )
        }
        method(
            "Lcom/android/server/pm/ScanPackageUtils;",
            "scanPackageOnly(Lcom/android/server/pm/ScanRequest;Lcom/android/server/pm/PackageManagerServiceInjector;ZJ)Lcom/android/server/pm/ScanResult;",
        ) {
            replace(
                "sget-boolean v0, Lcom/samsung/android/rune/PMRune;->PM_LDU:Z",
                "const/4 v0, 0x1",
            )
            replace(
                """
                sget-object v11, Lcom/samsung/android/server/pm/install/PackageBlockListPolicy;->sLduBlocklist:Ljava/util/HashSet;

                if-nez v11, :cond_0
                """.trimIndent(),
                """
                sget-object v11, Lcom/samsung/android/server/pm/install/PackageBlockListPolicy;->sBlocklist:Ljava/util/HashSet;

                if-nez v11, :cond_0
                """.trimIndent(),
            )
            replace(
                """
                sget-object v11, Lcom/samsung/android/server/pm/install/PackageBlockListPolicy;->sLduBlocklist:Ljava/util/HashSet;

                invoke-virtual {v11, v0}, Ljava/util/HashSet;->contains(Ljava/lang/Object;)Z
                """.trimIndent(),
                """
                sget-object v11, Lcom/samsung/android/server/pm/install/PackageBlockListPolicy;->sBlocklist:Ljava/util/HashSet;

                invoke-virtual {v11, v0}, Ljava/util/HashSet;->contains(Ljava/lang/Object;)Z
                """.trimIndent(),
            )
            replace(
                "const-string v11, \"/system/etc/ldu_blocklist.xml\"",
                "const-string v11, \"/system/etc/unica_blocklist.xml\"",
            )
            replace(
                "sput-object v12, Lcom/samsung/android/server/pm/install/PackageBlockListPolicy;->sLduBlocklist:Ljava/util/HashSet;",
                "sput-object v12, Lcom/samsung/android/server/pm/install/PackageBlockListPolicy;->sBlocklist:Ljava/util/HashSet;",
            )
        }
        method("Lcom/samsung/android/server/pm/lifecycle/PmLifecycleImpl;", "onSystemReady()V") {
            replace(
                """
                :goto_14
                iget-object v0, v1, Lcom/samsung/android/server/pm/lifecycle/PmLifecycleImpl;->mInjector:Lcom/android/server/pm/PackageManagerServiceInjector;

                iget-object v2, v0, Lcom/android/server/pm/PackageManagerServiceInjector;->mContext:Landroid/content/Context;

                invoke-virtual {v0}, Lcom/android/server/pm/PackageManagerServiceInjector;->getHandler()Landroid/os/Handler;

                move-result-object v0

                sget-object v3, Lcom/samsung/android/server/pm/install/PackageBlockListPolicy;->sLduBlocklist:Ljava/util/HashSet;

                invoke-virtual {v2}, Landroid/content/Context;->getContentResolver()Landroid/content/ContentResolver;

                move-result-object v2

                sget-object v3, Lcom/samsung/android/server/pm/install/PackageBlockListPolicy;->sIsRduDevice:Ljava/util/concurrent/atomic/AtomicBoolean;

                const-string/jumbo v4, "shopdemo"

                const/4 v5, 0x0

                invoke-static {v2, v4, v5}, Landroid/provider/Settings${'$'}Secure;->getInt(Landroid/content/ContentResolver;Ljava/lang/String;I)I

                move-result v6

                const/4 v7, 0x1

                if-ne v6, v7, :cond_18

                const/4 v6, 0x1

                goto :goto_15

                :cond_18
                move v6, v5

                :goto_15
                invoke-virtual {v3, v6}, Ljava/util/concurrent/atomic/AtomicBoolean;->set(Z)V

                invoke-static {v4}, Landroid/provider/Settings${'$'}Secure;->getUriFor(Ljava/lang/String;)Landroid/net/Uri;

                move-result-object v3

                new-instance v4, Lcom/samsung/android/server/pm/install/PackageBlockListPolicy${'$'}1;

                invoke-direct {v4, v0, v2}, Lcom/samsung/android/server/pm/install/PackageBlockListPolicy${'$'}1;-><init>(Landroid/os/Handler;Landroid/content/ContentResolver;)V

                const/4 v6, -0x1

                invoke-virtual {v2, v3, v5, v4, v6}, Landroid/content/ContentResolver;->registerContentObserver(Landroid/net/Uri;ZLandroid/database/ContentObserver;I)V
                """.trimIndent(),
                ":goto_14",
            )
        }
    }
}

private fun cscHooksAndSecureFolderMod(files: File) = samsungGeneralMod(
    id = "csc-hooks",
    title = "CSC feature hooks and Secure Folder quick switch",
    description = "Introduces LTI CscFeatureHooks for runtime CSC/country spoofing and enables quick switch to Secure Folder.",
) {
    apkJarPatch("framework-csc-hooks", Partition.SYSTEM, "system/framework/framework.jar") {
        addSmali(File(files, "csc/framework.jar"))
        method("Lcom/samsung/android/feature/SemCscFeature;", "getBoolean(Ljava/lang/String;)Z") {
            insertAfter(
                ".locals 4",
                """
                invoke-static {p1}, Lio/lti/CscFeatureHooks;->onGetBoolean(Ljava/lang/String;)Ljava/lang/Boolean;

                move-result-object v0

                if-eqz v0, :cond_lti_csc_b1

                invoke-virtual {v0}, Ljava/lang/Boolean;->booleanValue()Z

                move-result v0

                return v0

                :cond_lti_csc_b1
                """.trimIndent(),
            )
        }
        method("Lcom/samsung/android/feature/SemCscFeature;", "getBoolean(Ljava/lang/String;Z)Z") {
            insertAfter(
                ".locals 3",
                """
                invoke-static {p1}, Lio/lti/CscFeatureHooks;->onGetBoolean(Ljava/lang/String;)Ljava/lang/Boolean;

                move-result-object v0

                if-eqz v0, :cond_lti_csc_b2

                invoke-virtual {v0}, Ljava/lang/Boolean;->booleanValue()Z

                move-result v0

                return v0

                :cond_lti_csc_b2
                """.trimIndent(),
            )
        }
        method("Lcom/samsung/android/feature/SemCscFeature;", "getInt(Ljava/lang/String;)I") {
            insertAfter(
                ".locals 4",
                """
                invoke-static {p1}, Lio/lti/CscFeatureHooks;->onGetInt(Ljava/lang/String;)Ljava/lang/Integer;

                move-result-object v0

                if-eqz v0, :cond_lti_csc_i1

                invoke-virtual {v0}, Ljava/lang/Integer;->intValue()I

                move-result v0

                return v0

                :cond_lti_csc_i1
                """.trimIndent(),
            )
        }
        method("Lcom/samsung/android/feature/SemCscFeature;", "getInt(Ljava/lang/String;I)I") {
            insertAfter(
                ".locals 3",
                """
                invoke-static {p1}, Lio/lti/CscFeatureHooks;->onGetInt(Ljava/lang/String;)Ljava/lang/Integer;

                move-result-object v0

                if-eqz v0, :cond_lti_csc_i2

                invoke-virtual {v0}, Ljava/lang/Integer;->intValue()I

                move-result v0

                return v0

                :cond_lti_csc_i2
                """.trimIndent(),
            )
        }
        method("Lcom/samsung/android/feature/SemCscFeature;", "getString(Ljava/lang/String;)Ljava/lang/String;") {
            insertAfter(
                ".locals 4",
                """
                invoke-static {p1}, Lio/lti/CscFeatureHooks;->onGetString(Ljava/lang/String;)Ljava/lang/String;

                move-result-object v0

                if-eqz v0, :cond_lti_csc_s1

                return-object v0

                :cond_lti_csc_s1
                """.trimIndent(),
            )
        }
        method("Lcom/samsung/android/feature/SemCscFeature;", "getString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;") {
            insertAfter(
                ".locals 3",
                """
                invoke-static {p1}, Lio/lti/CscFeatureHooks;->onGetString(Ljava/lang/String;)Ljava/lang/String;

                move-result-object v0

                if-eqz v0, :cond_lti_csc_s2

                return-object v0

                :cond_lti_csc_s2
                """.trimIndent(),
            )
        }
        method("Landroid/os/SemSystemProperties;", "getCountryCode()Ljava/lang/String;") {
            insertAfter(
                ".locals 2",
                """
                invoke-static {}, Lio/lti/CscFeatureHooks;->onGetCountryCode()Ljava/lang/String;

                move-result-object v0

                if-eqz v0, :cond_lti_cc

                return-object v0

                :cond_lti_cc
                """.trimIndent(),
            )
        }
    }
    apkJarPatch("settings-secure-folder-switch", Partition.SYSTEM, "system/priv-app/SecSettings/SecSettings.apk") {
        method(
            "Lcom/samsung/android/settings/usefulfeature/Usefulfeature${'$'}1;",
            "getRawDataToIndex(Landroid/content/Context;)Ljava/util/List;",
        ) {
            replace(
                """
                const-string v1, "com.samsung.android.aliveprivacy"

                invoke-static {p1, v1}, Lcom/android/settings/Utils;->hasPackage(Landroid/content/Context;Ljava/lang/String;)Z

                move-result v1
                """.trimIndent(),
                "const/4 v1, 0x1",
            )
        }
        method(
            "Lcom/samsung/android/settings/usefulfeature/functionkey/FunctionKeyUtils;",
            "getFunctionKeyItems(Landroid/content/Context;ILjava/lang/String;)Ljava/util/List;",
        ) {
            replace(
                """
                sget-object v12, Lcom/samsung/android/settings/usefulfeature/functionkey/item/SecureFolderAction;->key:Ljava/lang/String;

                invoke-virtual {v12}, Ljava/lang/Object;->getClass()Ljava/lang/Class;

                invoke-static {v1, v0}, Lcom/android/settings/Utils;->hasPackage(Landroid/content/Context;Ljava/lang/String;)Z

                move-result v0
                """.trimIndent(),
                """
                sget-object v12, Lcom/samsung/android/settings/usefulfeature/functionkey/item/SecureFolderAction;->key:Ljava/lang/String;

                invoke-virtual {v12}, Ljava/lang/Object;->getClass()Ljava/lang/Class;

                const/4 v0, 0x1
                """.trimIndent(),
            )
        }
    }
}

private fun daagentMod() = samsungGeneralMod(
    id = "daagent",
    title = "Allow all user apps in Dual Messenger",
    description = "Replaces Samsung's static Dual Messenger whitelist with dynamic launcher querying in DAAgent.",
) {
    apkJarPatch("daagent-unlock-all", Partition.SYSTEM, "system/app/DAAgent/DAAgent.apk") {
        change("AndroidManifest.xml") {
            insertAfter(
                """                <action android:name="android.intent.action.MY_PACKAGE_REPLACED"/>
            </intent-filter>""",
                """            <intent-filter android:priority="1000">
                <action android:name="android.intent.action.PACKAGE_ADDED"/>
                <action android:name="android.intent.action.PACKAGE_REMOVED"/>
                <data android:scheme="package"/>
            </intent-filter>""",
            )
        }
        change("smali/com/samsung/android/da/daagent/provider/WhiteListApps.smali") {
            replace(
                ".field public static final DUAL_APP_WHITELIST_PACKAGES:[Ljava/lang/String;",
                """
                .field public static DUAL_APP_WHITELIST_PACKAGES:[Ljava/lang/String;

                .field public static sAppsListCount:I
                """.trimIndent(),
            )
            insertBefore(
                "# direct methods",
                """
                .method public static refreshWhiteList(Landroid/content/Context;)V
                    .locals 7

                    new-instance v0, Ljava/util/ArrayList;

                    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

                    new-instance v1, Landroid/content/Intent;

                    const-string v2, "android.intent.action.MAIN"

                    const/4 v3, 0x0

                    invoke-direct {v1, v2, v3}, Landroid/content/Intent;-><init>(Ljava/lang/String;Landroid/net/Uri;)V

                    const-string v2, "android.intent.category.LAUNCHER"

                    invoke-virtual {v1, v2}, Landroid/content/Intent;->addCategory(Ljava/lang/String;)Landroid/content/Intent;

                    invoke-virtual {p0}, Landroid/content/Context;->getPackageManager()Landroid/content/pm/PackageManager;

                    move-result-object p0

                    const/16 v2, 0x80

                    invoke-virtual {p0, v1, v2}, Landroid/content/pm/PackageManager;->queryIntentActivities(Landroid/content/Intent;I)Ljava/util/List;

                    move-result-object v1

                    invoke-interface {v1}, Ljava/util/List;->size()I

                    move-result v2

                    sget v3, Lcom/samsung/android/da/daagent/provider/WhiteListApps;->sAppsListCount:I

                    if-ne v2, v3, :cond_0

                    return-void

                    :cond_0
                    sput v2, Lcom/samsung/android/da/daagent/provider/WhiteListApps;->sAppsListCount:I

                    new-instance v2, Landroid/content/pm/ResolveInfo${'$'}DisplayNameComparator;

                    invoke-direct {v2, p0}, Landroid/content/pm/ResolveInfo${'$'}DisplayNameComparator;-><init>(Landroid/content/pm/PackageManager;)V

                    invoke-interface {v1, v2}, Ljava/util/List;->sort(Ljava/util/Comparator;)V

                    invoke-interface {v1}, Ljava/util/List;->iterator()Ljava/util/Iterator;

                    move-result-object p0

                    :cond_1
                    :goto_0
                    invoke-interface {p0}, Ljava/util/Iterator;->hasNext()Z

                    move-result v1

                    const/4 v2, 0x0

                    if-eqz v1, :cond_4

                    invoke-interface {p0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

                    move-result-object v1

                    check-cast v1, Landroid/content/pm/ResolveInfo;

                    iget-object v1, v1, Landroid/content/pm/ResolveInfo;->activityInfo:Landroid/content/pm/ActivityInfo;

                    iget-object v1, v1, Landroid/content/pm/ActivityInfo;->applicationInfo:Landroid/content/pm/ApplicationInfo;

                    iget v3, v1, Landroid/content/pm/ApplicationInfo;->flags:I

                    and-int/lit16 v3, v3, 0x81

                    const/4 v4, 0x1

                    if-nez v3, :cond_2

                    move v3, v4

                    goto :goto_1

                    :cond_2
                    move v3, v2

                    :goto_1
                    iget-object v5, v1, Landroid/content/pm/ApplicationInfo;->metaData:Landroid/os/Bundle;

                    if-eqz v5, :cond_3

                    const-string v6, "com.samsung.android.multiuser.install_only_owner"

                    invoke-virtual {v5, v6, v2}, Landroid/os/Bundle;->getBoolean(Ljava/lang/String;Z)Z

                    move-result v5

                    if-eqz v5, :cond_3

                    move v2, v4

                    :cond_3
                    if-eqz v3, :cond_1

                    if-nez v2, :cond_1

                    iget-object v1, v1, Landroid/content/pm/ApplicationInfo;->packageName:Ljava/lang/String;

                    invoke-interface {v0, v1}, Ljava/util/List;->add(Ljava/lang/Object;)Z

                    goto :goto_0

                    :cond_4
                    new-array p0, v2, [Ljava/lang/String;

                    invoke-interface {v0, p0}, Ljava/util/List;->toArray([Ljava/lang/Object;)[Ljava/lang/Object;

                    move-result-object p0

                    check-cast p0, [Ljava/lang/String;

                    sput-object p0, Lcom/samsung/android/da/daagent/provider/WhiteListApps;->DUAL_APP_WHITELIST_PACKAGES:[Ljava/lang/String;

                    return-void
                .end method
                """.trimIndent() + "\n\n",
            )
        }
        method(
            "Lcom/samsung/android/da/daagent/provider/DualAppProvider;",
            "query(Landroid/net/Uri;[Ljava/lang/String;Ljava/lang/String;[Ljava/lang/String;Ljava/lang/String;)Landroid/database/Cursor;",
        ) {
            replace(
                """
                sget-object p2, Lcom/samsung/android/da/daagent/utils/DAUtility;->mSalesCode:Ljava/lang/String;

                if-eqz p2, :cond_d

                sget-object p3, Lcom/samsung/android/da/daagent/provider/WhiteListApps;->CHINA_SALES_CODES:[Ljava/lang/String;

                array-length p4, p3

                move v0, p5

                :goto_8
                if-ge v0, p4, :cond_d

                aget-object v1, p3, v0

                invoke-virtual {v1, p2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

                move-result v1

                if-eqz v1, :cond_c

                sget-object p1, Lcom/samsung/android/da/daagent/provider/WhiteListApps;->DUAL_APP_WHITELIST_PACKAGES_FOR_CHINA:[Ljava/lang/String;

                goto :goto_9

                :cond_c
                add-int/lit8 v0, v0, 0x1

                goto :goto_8

                :cond_d
                :goto_9
                """.trimIndent(),
                "",
            )
        }
        method(
            "Lcom/samsung/android/da/daagent/receiver/DualAppIntentReceiver;",
            "onReceive(Landroid/content/Context;Landroid/content/Intent;)V",
        ) {
            insertBefore(
                "invoke-static {v2}, Lcom/samsung/android/da/daagent/service/SendSaLogService;->schedule(Landroid/content/Context;)V",
                "invoke-static {v2}, Lcom/samsung/android/da/daagent/utils/DAUtility;->updateWhitelistAppsInSystemServer(Landroid/content/Context;)V",
            )
            replace(
                """
                :cond_12
                invoke-static {v2}, Lcom/samsung/android/da/daagent/utils/DAUtility;->updateWhitelistAppsInSystemServer(Landroid/content/Context;)V
                """.trimIndent(),
                ":cond_12",
            )
            replace(
                """
                if-eqz v0, :cond_23

                invoke-static {v2}, Lcom/samsung/android/da/daagent/utils/DAUtility;->updateWhitelistAppsInSystemServer(Landroid/content/Context;)V

                :cond_23
                """.trimIndent(),
                """
                if-nez v0, :cond_23

                const-string v0, "android.intent.action.PACKAGE_ADDED"

                invoke-virtual {v0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

                move-result v0

                if-nez v0, :cond_23

                const-string v0, "android.intent.action.PACKAGE_REMOVED"

                invoke-virtual {v0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

                move-result v0

                if-eqz v0, :cond_lti_da_skip

                :cond_23
                invoke-static {v2}, Lcom/samsung/android/da/daagent/utils/DAUtility;->updateWhitelistAppsInSystemServer(Landroid/content/Context;)V

                :cond_lti_da_skip
                """.trimIndent(),
            )
        }
        method(
            "Lcom/samsung/android/da/daagent/utils/DAUtility;",
            "updateWhitelistAppsInSystemServer(Landroid/content/Context;)V",
        ) {
            replace(
                """
                sget-object v2, Lcom/samsung/android/da/daagent/provider/WhiteListApps;->DUAL_APP_WHITELIST_PACKAGES:[Ljava/lang/String;

                sget-object v3, Lcom/samsung/android/da/daagent/utils/DAUtility;->mSalesCode:Ljava/lang/String;

                const/4 v4, 0x0

                if-eqz v3, :cond_1

                sget-object v5, Lcom/samsung/android/da/daagent/provider/WhiteListApps;->CHINA_SALES_CODES:[Ljava/lang/String;

                array-length v6, v5

                move v7, v4

                :goto_0
                if-ge v7, v6, :cond_1

                aget-object v8, v5, v7

                invoke-virtual {v8, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

                move-result v8

                if-eqz v8, :cond_0

                sget-object v2, Lcom/samsung/android/da/daagent/provider/WhiteListApps;->DUAL_APP_WHITELIST_PACKAGES_FOR_CHINA:[Ljava/lang/String;

                goto :goto_1

                :cond_0
                add-int/lit8 v7, v7, 0x1

                goto :goto_0

                :cond_1
                :goto_1
                """.trimIndent(),
                """
                invoke-static {p0}, Lcom/samsung/android/da/daagent/provider/WhiteListApps;->refreshWhiteList(Landroid/content/Context;)V

                sget-object v2, Lcom/samsung/android/da/daagent/provider/WhiteListApps;->DUAL_APP_WHITELIST_PACKAGES:[Ljava/lang/String;

                const/4 v4, 0x0
                """.trimIndent(),
            )
        }
    }
}

private fun deknoxKnoxGuardMod() = samsungGeneralMod(
    id = "deknox-knoxguard",
    title = "Disable KnoxGuard service",
    description = "Prevents KnoxGuardSeService from initializing at boot.",
) {
    apkJarPatch("services-disable-knoxguard", Partition.SYSTEM, "system/framework/services.jar") {
        method("Lcom/samsung/android/knoxguard/service/KnoxGuardSeService;", "<init>(Landroid/content/Context;)V") {
            replace(
                """
                .locals 1

                invoke-direct {p0}, Lcom/samsung/android/knoxguard/IKnoxGuardManager${'$'}Stub;-><init>()V

                const/4 v0, 0x0

                iput-object v0, p0, Lcom/samsung/android/knoxguard/service/KnoxGuardSeService;->mConnectivityManagerService:Landroid/net/ConnectivityManager;

                sput-object p1, Lcom/samsung/android/knoxguard/service/KnoxGuardSeService;->mContext:Landroid/content/Context;

                invoke-static {}, Lcom/samsung/android/knoxguard/service/utils/Utils;->getStateAndSetToKGSystemProperty()I

                move-result p1

                sget-object v0, Lcom/samsung/android/knoxguard/service/KnoxGuardSeService;->mContext:Landroid/content/Context;

                invoke-virtual {p0, v0}, Lcom/samsung/android/knoxguard/service/KnoxGuardSeService;->registerReceiver(Landroid/content/Context;)V

                sget-object v0, Lcom/samsung/android/knoxguard/service/KnoxGuardSeService;->mContext:Landroid/content/Context;

                invoke-virtual {p0, v0, p1}, Lcom/samsung/android/knoxguard/service/KnoxGuardSeService;->registerAlarmReceiver(Landroid/content/Context;I)V

                invoke-static {p1}, Lcom/samsung/android/knoxguard/service/KnoxGuardSeService;->registerUserPresentReceiverIfLocked(I)V

                sget-object p0, Lcom/samsung/android/knoxguard/service/KnoxGuardSeService;->mContext:Landroid/content/Context;

                sget-object v0, Lcom/samsung/android/knoxguard/service/KnoxGuardSeService;->opListener:Landroid/app/AppOpsManager${'$'}OnOpChangedInternalListener;

                invoke-static {p0, p1, v0}, Lcom/samsung/android/knoxguard/service/utils/IntegritySeUtil;->setInitialState(Landroid/content/Context;ILandroid/app/AppOpsManager${'$'}OnOpChangedInternalListener;)V

                return-void
                """.trimIndent(),
                """
                .locals 0

                invoke-direct {p0}, Lcom/samsung/android/knoxguard/IKnoxGuardManager${'$'}Stub;-><init>()V

                const/4 p1, 0x0

                iput-object p1, p0, Lcom/samsung/android/knoxguard/service/KnoxGuardSeService;->mConnectivityManagerService:Landroid/net/ConnectivityManager;

                new-instance p0, Ljava/lang/UnsupportedOperationException;

                const-string p1, "KnoxGuard is unsupported"

                invoke-direct {p0, p1}, Ljava/lang/UnsupportedOperationException;-><init>(Ljava/lang/String;)V

                throw p0
                """.trimIndent(),
            )
        }
    }
}

private fun gamesPropsMod(files: File) = samsungGeneralMod(
    id = "gamesprops",
    title = "Game graphics device property spoofing",
    description = "Installs LTI GamesPropsUtils to spoof flagship device models for supported mobile games.",
) {
    apkJarPatch("framework-gamesprops", Partition.SYSTEM, "system/framework/framework.jar") {
        addSmali(File(files, "gamesprops/framework.jar"))
        method("Landroid/app/Instrumentation;", "newApplication(Ljava/lang/Class;Landroid/content/Context;)Landroid/app/Application;") {
            insertBefore(
                "return-object p0",
                "invoke-static {p1}, Lio/lti/GamesPropsUtils;->setProps(Landroid/content/Context;)V",
            )
        }
        method(
            "Landroid/app/Instrumentation;",
            "newApplication(Ljava/lang/ClassLoader;Ljava/lang/String;Landroid/content/Context;)Landroid/app/Application;",
        ) {
            insertBefore(
                "return-object p0",
                "invoke-static {p3}, Lio/lti/GamesPropsUtils;->setProps(Landroid/content/Context;)V",
            )
        }
    }
}

private fun hmaSamsungMod(files: File) = samsungGeneralMod(
    id = "hma",
    title = "Built-in Hide My App List (Samsung)",
    description = "Hides configured packages from non-system callers in PackageManager and ApplicationPackageManager.",
) {
    apkJarPatch("framework-hma", Partition.SYSTEM, "system/framework/framework.jar") {
        addSmali(File(files, "hma/framework.jar"))
        method("Landroid/app/ApplicationPackageManager;", "hasSystemFeature(Ljava/lang/String;I)Z") {
            insertAfter(
                ".locals 2",
                """
                const-string/jumbo v0, "io.mesalabs.unica.hma"

                invoke-virtual {v0, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

                move-result v0

                if-eqz v0, :cond_lti_hma_feat

                const/4 v0, 0x1

                return v0

                :cond_lti_hma_feat
                """.trimIndent(),
            )
        }
    }
    apkJarPatch("services-hma", Partition.SYSTEM, "system/framework/services.jar") {
        change("smali_classes2/com/android/server/pm/ComputerEngine.smali") {
            insertBefore(
                "\n# virtual methods",
                """
                .method private static isBootCompleted()Z
                    .locals 2

                    const-string/jumbo v0, "sys.boot_completed"

                    const/4 v1, 0x0

                    invoke-static {v0, v1}, Landroid/os/SystemProperties;->getBoolean(Ljava/lang/String;Z)Z

                    move-result v0

                    return v0
                .end method

                .method private static isCallerSystem(I)Z
                    .locals 1

                    invoke-static {p0}, Landroid/os/UserHandle;->getAppId(I)I

                    move-result p0

                    const/16 v0, 0x2710

                    if-ge p0, v0, :cond_lti_hma_sys

                    const/4 p0, 0x1

                    goto :goto_lti_hma_sys

                    :cond_lti_hma_sys
                    const/4 p0, 0x0

                    :goto_lti_hma_sys
                    return p0
                .end method

                .method private canHideApp(ILjava/lang/String;)Z
                    .locals 2

                    const/4 v0, 0x0

                    if-nez p2, :cond_lti_hma_nn

                    return v0

                    :cond_lti_hma_nn
                    invoke-static {}, Lcom/android/server/pm/ComputerEngine;->isBootCompleted()Z

                    move-result v1

                    if-nez v1, :cond_lti_hma_bc

                    return v0

                    :cond_lti_hma_bc
                    invoke-static {p1}, Lcom/android/server/pm/ComputerEngine;->isCallerSystem(I)Z

                    move-result v1

                    if-eqz v1, :cond_lti_hma_cs

                    return v0

                    :cond_lti_hma_cs
                    const-string v1, "android"

                    invoke-virtual {p2, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

                    move-result v1

                    if-nez v1, :cond_lti_hma_ex

                    const-string v1, "com.android."

                    invoke-virtual {p2, v1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

                    move-result v1

                    if-nez v1, :cond_lti_hma_ex

                    const-string v1, "com.google.android."

                    invoke-virtual {p2, v1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

                    move-result v1

                    if-nez v1, :cond_lti_hma_ex

                    const-string v1, "com.samsung.android."

                    invoke-virtual {p2, v1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

                    move-result v1

                    if-nez v1, :cond_lti_hma_ex

                    const-string v1, "com.sec."

                    invoke-virtual {p2, v1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

                    move-result v1

                    if-eqz v1, :cond_lti_hma_chk

                    :cond_lti_hma_ex
                    return v0

                    :cond_lti_hma_chk
                    invoke-virtual {p0, p1}, Lcom/android/server/pm/ComputerEngine;->getPackagesForUid(I)[Ljava/lang/String;

                    move-result-object p0

                    if-eqz p0, :cond_lti_hma_ret

                    array-length p1, p0

                    const/4 v1, 0x0

                    :goto_lti_hma_lp
                    if-ge v1, p1, :cond_lti_hma_ret

                    aget-object v0, p0, v1

                    invoke-virtual {v0, p2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

                    move-result v0

                    if-eqz v0, :cond_lti_hma_nx

                    const/4 v0, 0x0

                    return v0

                    :cond_lti_hma_nx
                    add-int/lit8 v1, v1, 0x1

                    goto :goto_lti_hma_lp

                    :cond_lti_hma_ret
                    const/4 v0, 0x1

                    return v0
                .end method
                """.trimIndent(),
            )
        }
        method(
            "Lcom/android/server/pm/ComputerEngine;",
            "getPackageInfo(Ljava/lang/String;JI)Landroid/content/pm/PackageInfo;",
        ) {
            insertAfter(
                """
                invoke-static {}, Landroid/os/Binder;->getCallingUid()I

                move-result v1
                """.trimIndent(),
                """
                invoke-direct {p0, v1, p1}, Lcom/android/server/pm/ComputerEngine;->canHideApp(ILjava/lang/String;)Z

                move-result v0

                if-eqz v0, :cond_lti_hma_gpi

                invoke-static {p1}, Lio/lti/HideAppListUtils;->shouldHideAppList(Ljava/lang/String;)Z

                move-result v0

                if-eqz v0, :cond_lti_hma_gpi

                const/4 v0, 0x0

                return-object v0

                :cond_lti_hma_gpi
                """.trimIndent(),
            )
        }
        method(
            "Lcom/android/server/pm/ComputerEngine;",
            "getApplicationInfo(Ljava/lang/String;JI)Landroid/content/pm/ApplicationInfo;",
        ) {
            insertAfter(
                """
                invoke-static {}, Landroid/os/Binder;->getCallingUid()I

                move-result v1
                """.trimIndent(),
                """
                invoke-direct {p0, v1, p1}, Lcom/android/server/pm/ComputerEngine;->canHideApp(ILjava/lang/String;)Z

                move-result v0

                if-eqz v0, :cond_lti_hma_gai

                invoke-static {p1}, Lio/lti/HideAppListUtils;->shouldHideAppList(Ljava/lang/String;)Z

                move-result v0

                if-eqz v0, :cond_lti_hma_gai

                const/4 v0, 0x0

                return-object v0

                :cond_lti_hma_gai
                """.trimIndent(),
            )
        }
        method(
            "Lcom/android/server/pm/ComputerEngine;",
            "shouldFilterApplication(Lcom/android/server/pm/pkg/PackageStateInternal;II)Z",
        ) {
            insertAfter(
                ".locals 8",
                """
                if-eqz p1, :cond_lti_hma_sfa

                invoke-interface {p1}, Lcom/android/server/pm/pkg/PackageStateInternal;->getPackageName()Ljava/lang/String;

                move-result-object v0

                invoke-direct {p0, p2, v0}, Lcom/android/server/pm/ComputerEngine;->canHideApp(ILjava/lang/String;)Z

                move-result v1

                if-eqz v1, :cond_lti_hma_sfa

                invoke-static {v0}, Lio/lti/HideAppListUtils;->shouldHideAppList(Ljava/lang/String;)Z

                move-result v0

                if-eqz v0, :cond_lti_hma_sfa

                const/4 v0, 0x1

                return v0

                :cond_lti_hma_sfa
                """.trimIndent(),
            )
        }
        method(
            "Lcom/android/server/pm/ComputerEngine;",
            "getInstalledPackages(JI)Landroid/content/pm/ParceledListSlice;",
        ) {
            insertAfter(
                """
                new-instance v0, Landroid/content/pm/ParceledListSlice;

                invoke-direct {v0, v6}, Landroid/content/pm/ParceledListSlice;-><init>(Ljava/util/List;)V
                """.trimIndent(),
                """
                invoke-static {}, Landroid/os/Binder;->getCallingUid()I

                move-result v1

                invoke-static {v1}, Lcom/android/server/pm/ComputerEngine;->isCallerSystem(I)Z

                move-result v1

                if-nez v1, :cond_lti_hma_gip

                invoke-static {v0}, Lio/lti/HideAppListUtils;->filterInstalledPackages(Landroid/content/pm/ParceledListSlice;)Landroid/content/pm/ParceledListSlice;

                move-result-object v0

                :cond_lti_hma_gip
                """.trimIndent(),
            )
        }
    }
}

private fun keyboxMod(files: File) = samsungGeneralMod(
    id = "keybox",
    title = "Keybox keystore imitation hooks",
    description = "Installs LTI KeyboxImitationHooks into framework KeyStore2/IKeystoreService/IKeystoreSecurityLevel and KeymasterUtils.",
) {
    apkJarPatch("framework-keybox", Partition.SYSTEM, "system/framework/framework.jar") {
        addSmali(File(files, "keybox/framework.jar"))
        method(
            "Landroid/security/KeyStore2;",
            "lambda${'$'}getSecurityLevel${'$'}6(ILandroid/system/keystore2/IKeystoreService;)Landroid/security/KeyStoreSecurityLevel;",
        ) {
            replace(
                """
                .locals 1
                .annotation system Ldalvik/annotation/Throws;
                    value = {
                        Landroid/os/RemoteException;
                    }
                .end annotation

                new-instance v0, Landroid/security/KeyStoreSecurityLevel;

                invoke-interface {p1, p0}, Landroid/system/keystore2/IKeystoreService;->getSecurityLevel(I)Landroid/system/keystore2/IKeystoreSecurityLevel;

                move-result-object p0

                invoke-direct {v0, p0}, Landroid/security/KeyStoreSecurityLevel;-><init>(Landroid/system/keystore2/IKeystoreSecurityLevel;)V

                return-object v0
                """.trimIndent(),
                """
                .locals 2
                .annotation system Ldalvik/annotation/Throws;
                    value = {
                        Landroid/os/RemoteException;
                    }
                .end annotation

                new-instance v0, Landroid/security/KeyStoreSecurityLevel;

                invoke-interface {p1, p0}, Landroid/system/keystore2/IKeystoreService;->getSecurityLevel(I)Landroid/system/keystore2/IKeystoreSecurityLevel;

                move-result-object v1

                invoke-direct {v0, v1}, Landroid/security/KeyStoreSecurityLevel;-><init>(Landroid/system/keystore2/IKeystoreSecurityLevel;)V

                invoke-static {v1, p0}, Lio/lti/KeyboxImitationHooks;->setSecurityLevel(Landroid/system/keystore2/IKeystoreSecurityLevel;I)V

                return-object v0
                """.trimIndent(),
            )
        }
        method(
            "Landroid/system/keystore2/IKeystoreSecurityLevel${'$'}Stub${'$'}Proxy;",
            "createOperation(Landroid/system/keystore2/KeyDescriptor;[Landroid/hardware/security/keymint/KeyParameter;Z)Landroid/system/keystore2/CreateOperationResponse;",
        ) {
            insertBefore(
                "invoke-virtual {p0}, Landroid/system/keystore2/IKeystoreSecurityLevel${'$'}Stub${'$'}Proxy;->asBinder()Landroid/os/IBinder;",
                """
                invoke-static {p1, p2}, Lio/lti/KeyboxImitationHooks;->onCreateOperation(Landroid/system/keystore2/KeyDescriptor;[Landroid/hardware/security/keymint/KeyParameter;)Landroid/system/keystore2/CreateOperationResponse;

                move-result-object v0

                if-eqz v0, :cond_lti_kb_cop

                return-object v0

                :cond_lti_kb_cop
                """.trimIndent(),
            )
        }
        method(
            "Landroid/system/keystore2/IKeystoreSecurityLevel${'$'}Stub${'$'}Proxy;",
            "deleteKey(Landroid/system/keystore2/KeyDescriptor;)V",
        ) {
            insertBefore(
                "invoke-virtual {p0}, Landroid/system/keystore2/IKeystoreSecurityLevel${'$'}Stub${'$'}Proxy;->asBinder()Landroid/os/IBinder;",
                """
                invoke-static {p1}, Lio/lti/KeyboxImitationHooks;->onDeleteKey(Landroid/system/keystore2/KeyDescriptor;)Z

                move-result v0

                if-eqz v0, :cond_lti_kb_sl_del

                return-void

                :cond_lti_kb_sl_del
                """.trimIndent(),
            )
        }
        method(
            "Landroid/system/keystore2/IKeystoreSecurityLevel${'$'}Stub${'$'}Proxy;",
            "generateKey(Landroid/system/keystore2/KeyDescriptor;Landroid/system/keystore2/KeyDescriptor;[Landroid/hardware/security/keymint/KeyParameter;I[B)Landroid/system/keystore2/KeyMetadata;",
        ) {
            insertBefore(
                "invoke-virtual {p0}, Landroid/system/keystore2/IKeystoreSecurityLevel${'$'}Stub${'$'}Proxy;->asBinder()Landroid/os/IBinder;",
                """
                invoke-static {p1, p2, p3}, Lio/lti/KeyboxImitationHooks;->onGenerateKey(Landroid/system/keystore2/KeyDescriptor;Landroid/system/keystore2/KeyDescriptor;[Landroid/hardware/security/keymint/KeyParameter;)Landroid/system/keystore2/KeyMetadata;

                move-result-object v0

                if-eqz v0, :cond_lti_kb_gen

                return-object v0

                :cond_lti_kb_gen
                """.trimIndent(),
            )
        }
        method(
            "Landroid/system/keystore2/IKeystoreSecurityLevel${'$'}Stub${'$'}Proxy;",
            "importKey(Landroid/system/keystore2/KeyDescriptor;Landroid/system/keystore2/KeyDescriptor;[Landroid/hardware/security/keymint/KeyParameter;I[B)Landroid/system/keystore2/KeyMetadata;",
        ) {
            insertBefore(
                "invoke-virtual {p0}, Landroid/system/keystore2/IKeystoreSecurityLevel${'$'}Stub${'$'}Proxy;->asBinder()Landroid/os/IBinder;",
                """
                invoke-static {p1, p3, p5}, Lio/lti/KeyboxImitationHooks;->onImportKey(Landroid/system/keystore2/KeyDescriptor;[Landroid/hardware/security/keymint/KeyParameter;[B)Landroid/system/keystore2/KeyMetadata;

                move-result-object v0

                if-eqz v0, :cond_lti_kb_imp

                return-object v0

                :cond_lti_kb_imp
                """.trimIndent(),
            )
        }
        method(
            "Landroid/system/keystore2/IKeystoreService${'$'}Stub${'$'}Proxy;",
            "deleteKey(Landroid/system/keystore2/KeyDescriptor;)V",
        ) {
            insertBefore(
                "invoke-virtual {p0}, Landroid/system/keystore2/IKeystoreService${'$'}Stub${'$'}Proxy;->asBinder()Landroid/os/IBinder;",
                """
                invoke-static {p1}, Lio/lti/KeyboxImitationHooks;->onDeleteKey(Landroid/system/keystore2/KeyDescriptor;)Z

                move-result v0

                if-eqz v0, :cond_lti_kb_svc_del

                return-void

                :cond_lti_kb_svc_del
                """.trimIndent(),
            )
        }
        method(
            "Landroid/system/keystore2/IKeystoreService${'$'}Stub${'$'}Proxy;",
            "getKeyEntry(Landroid/system/keystore2/KeyDescriptor;)Landroid/system/keystore2/KeyEntryResponse;",
        ) {
            insertBefore(
                "invoke-virtual {p0}, Landroid/system/keystore2/IKeystoreService${'$'}Stub${'$'}Proxy;->asBinder()Landroid/os/IBinder;",
                """
                invoke-static {p1}, Lio/lti/KeyboxImitationHooks;->onGetKeyEntry(Landroid/system/keystore2/KeyDescriptor;)Landroid/system/keystore2/KeyEntryResponse;

                move-result-object v0

                if-eqz v0, :cond_lti_kb_gke

                return-object v0

                :cond_lti_kb_gke
                """.trimIndent(),
            )
        }
        method(
            "Landroid/system/keystore2/IKeystoreService${'$'}Stub${'$'}Proxy;",
            "getNumberOfEntries(IJ)I",
        ) {
            insertBefore(
                "invoke-virtual {p0}, Landroid/system/keystore2/IKeystoreService${'$'}Stub${'$'}Proxy;->asBinder()Landroid/os/IBinder;",
                """
                invoke-static {p1}, Lio/lti/KeyboxImitationHooks;->onGetNumberOfEntries(I)Ljava/lang/Integer;

                move-result-object v0

                if-eqz v0, :cond_lti_kb_gnoe

                invoke-virtual {v0}, Ljava/lang/Integer;->intValue()I

                move-result p0

                return p0

                :cond_lti_kb_gnoe
                """.trimIndent(),
            )
        }
        method(
            "Landroid/system/keystore2/IKeystoreService${'$'}Stub${'$'}Proxy;",
            "listEntries(IJ)[Landroid/system/keystore2/KeyDescriptor;",
        ) {
            insertBefore(
                "invoke-virtual {p0}, Landroid/system/keystore2/IKeystoreService${'$'}Stub${'$'}Proxy;->asBinder()Landroid/os/IBinder;",
                """
                invoke-static {p1}, Lio/lti/KeyboxImitationHooks;->onListEntries(I)[Landroid/system/keystore2/KeyDescriptor;

                move-result-object v0

                if-eqz v0, :cond_lti_kb_le

                return-object v0

                :cond_lti_kb_le
                """.trimIndent(),
            )
        }
        method(
            "Landroid/system/keystore2/IKeystoreService${'$'}Stub${'$'}Proxy;",
            "listEntriesBatched(IJLjava/lang/String;)[Landroid/system/keystore2/KeyDescriptor;",
        ) {
            insertBefore(
                "invoke-virtual {p0}, Landroid/system/keystore2/IKeystoreService${'$'}Stub${'$'}Proxy;->asBinder()Landroid/os/IBinder;",
                """
                invoke-static {p1, p4}, Lio/lti/KeyboxImitationHooks;->onListEntriesBatched(ILjava/lang/String;)[Landroid/system/keystore2/KeyDescriptor;

                move-result-object v0

                if-eqz v0, :cond_lti_kb_leb

                return-object v0

                :cond_lti_kb_leb
                """.trimIndent(),
            )
        }
        method(
            "Landroid/system/keystore2/IKeystoreService${'$'}Stub${'$'}Proxy;",
            "updateSubcomponent(Landroid/system/keystore2/KeyDescriptor;[B[B)V",
        ) {
            insertBefore(
                "invoke-virtual {p0}, Landroid/system/keystore2/IKeystoreService${'$'}Stub${'$'}Proxy;->asBinder()Landroid/os/IBinder;",
                """
                invoke-static {p1, p2, p3}, Lio/lti/KeyboxImitationHooks;->onUpdateSubcomponent(Landroid/system/keystore2/KeyDescriptor;[B[B)Z

                move-result v0

                if-eqz v0, :cond_lti_kb_upd

                return-void

                :cond_lti_kb_upd
                """.trimIndent(),
            )
        }
        method("Landroid/security/keystore2/KeymasterUtils;", "isKeyMintDevice(I)Z") {
            insertBefore(
                "const/16 v0, 0x64",
                """
                const-string v0, "persist.sys.lti.keybox"

                const/4 v1, 0x0

                invoke-static {v0, v1}, Landroid/os/SemSystemProperties;->getBoolean(Ljava/lang/String;Z)Z

                move-result v0

                const/4 v2, 0x1

                if-eqz v0, :cond_lti_kb_kmd

                return v2

                :cond_lti_kb_kmd
                """.trimIndent(),
            )
        }
        method(
            "Lcom/android/internal/org/bouncycastle/jcajce/provider/asymmetric/EC${'$'}Mappings;",
            "configure(Lcom/android/internal/org/bouncycastle/jcajce/provider/config/ConfigurableProvider;)V",
        ) {
            replace(
                """
                .locals 0

                return-void
                """.trimIndent(),
                """
                .locals 1

                const-string v0, "KeyPairGenerator.EC"

                const-string p0, "com.android.internal.org.bouncycastle.jcajce.provider.asymmetric.ec.KeyPairGeneratorSpi${'$'}EC"

                invoke-interface {p1, v0, p0}, Lcom/android/internal/org/bouncycastle/jcajce/provider/config/ConfigurableProvider;->addAlgorithm(Ljava/lang/String;Ljava/lang/String;)V

                const-string v0, "KeyPairGenerator.ECDSA"

                const-string p0, "com.android.internal.org.bouncycastle.jcajce.provider.asymmetric.ec.KeyPairGeneratorSpi${'$'}ECDSA"

                invoke-interface {p1, v0, p0}, Lcom/android/internal/org/bouncycastle/jcajce/provider/config/ConfigurableProvider;->addAlgorithm(Ljava/lang/String;Ljava/lang/String;)V

                return-void
                """.trimIndent(),
            )
        }
    }
}

private fun knoxPatchMod(files: File) = samsungGeneralMod(
    id = "knoxpatch",
    title = "KnoxPatch hooks and ICD bypass",
    description = "Removes WSM libraries, installs KnoxPatchHooks, and bypasses SAK/DRK/ICD/root checks in services and knoxsdk.",
) {
    delete("delete-wsm-lib-txt", Partition.SYSTEM, "system/etc/public.libraries-wsm.samsung.txt")
    delete("delete-wsm-lib32", Partition.SYSTEM, "system/lib/libhal.wsm.samsung.so")
    delete("delete-wsm-aidl32", Partition.SYSTEM, "system/lib/vendor.samsung.hardware.security.wsm.service-V1-ndk.so")
    delete("delete-wsm-lib64", Partition.SYSTEM, "system/lib64/libhal.wsm.samsung.so")
    delete("delete-wsm-aidl64", Partition.SYSTEM, "system/lib64/vendor.samsung.hardware.security.wsm.service-V1-ndk.so")
    propertyDelete("delete-iccc-prop", Partition.SYSTEM, "system/build.prop", "ro.config.iccc_version")
    propertyPatch("disable-wfd-hdcp", Partition.SYSTEM, "system/build.prop", "wlan.wfd.hdcp", literal("disable"))
    apkJarPatch("framework-knoxpatch", Partition.SYSTEM, "system/framework/framework.jar") {
        addSmali(File(files, "knoxpatch/framework.jar"))
        method("Landroid/app/Instrumentation;", "newApplication(Ljava/lang/Class;Landroid/content/Context;)Landroid/app/Application;") {
            insertBefore(
                "return-object p0",
                "invoke-static {p1}, Lio/lti/KnoxPatchHooks;->init(Landroid/content/Context;)V",
            )
        }
        method(
            "Landroid/app/Instrumentation;",
            "newApplication(Ljava/lang/ClassLoader;Ljava/lang/String;Landroid/content/Context;)Landroid/app/Application;",
        ) {
            insertBefore(
                "return-object p0",
                "invoke-static {p3}, Lio/lti/KnoxPatchHooks;->init(Landroid/content/Context;)V",
            )
        }
        method("Landroid/os/SystemProperties;", "get(Ljava/lang/String;)Ljava/lang/String;") {
            replace(
                """
                .locals 0
                .annotation runtime Landroid/annotation/SystemApi;
                .end annotation

                invoke-static {p0}, Landroid/os/SystemProperties;->native_get(Ljava/lang/String;)Ljava/lang/String;
                """.trimIndent(),
                """
                .locals 1
                .annotation runtime Landroid/annotation/SystemApi;
                .end annotation

                invoke-static {p0}, Lio/lti/KnoxPatchHooks;->onSystemPropertiesGet(Ljava/lang/String;)Ljava/lang/String;

                move-result-object v0

                if-eqz v0, :cond_lti_kp_sp1

                return-object v0

                :cond_lti_kp_sp1
                invoke-static {p0}, Landroid/os/SystemProperties;->native_get(Ljava/lang/String;)Ljava/lang/String;
                """.trimIndent(),
            )
        }
        method("Landroid/os/SystemProperties;", "get(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;") {
            replace(
                """
                .locals 0
                .annotation runtime Landroid/annotation/SystemApi;
                .end annotation

                invoke-static {p0, p1}, Landroid/os/SystemProperties;->native_get(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;
                """.trimIndent(),
                """
                .locals 1
                .annotation runtime Landroid/annotation/SystemApi;
                .end annotation

                invoke-static {p0}, Lio/lti/KnoxPatchHooks;->onSystemPropertiesGet(Ljava/lang/String;)Ljava/lang/String;

                move-result-object v0

                if-eqz v0, :cond_lti_kp_sp2

                return-object v0

                :cond_lti_kp_sp2
                invoke-static {p0, p1}, Landroid/os/SystemProperties;->native_get(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;
                """.trimIndent(),
            )
        }
    }
    apkJarPatch("knoxsdk-knoxpatch", Partition.SYSTEM, "system/framework/knoxsdk.jar") {
        method("Lcom/samsung/android/knox/EnterpriseDeviceManager;", "getAPILevel()I") {
            insertAfter(
                ".locals 2",
                """
                invoke-static {}, Lio/lti/KnoxPatchHooks;->onEDMGetAPILevel()I

                move-result v0

                return v0
                """.trimIndent(),
            )
        }
    }
    apkJarPatch("keystoreutils-icd-bypass", Partition.SYSTEM, "system/framework/samsungkeystoreutils.jar") {
        method("Lcom/samsung/android/security/keystore/AttestParameterSpec;", "isVerifiableIntegrity()Z") {
            insertAfter(
                ".locals 1",
                """
                const/4 v0, 0x1

                return v0
                """.trimIndent(),
            )
        }
    }
    apkJarPatch("services-knoxpatch", Partition.SYSTEM, "system/framework/services.jar") {
        method(
            "Lcom/android/server/devicepolicy/DevicePolicyManagerService;",
            "setDeviceOwner(Landroid/content/ComponentName;IZ)Z",
        ) {
            replace(
                """
                const-class v14, Lcom/samsung/android/security/keystore/AttestParameterSpec${'$'}Builder;

                const-string/jumbo v15, "mVerifiableIntegrity"

                invoke-virtual {v14, v15}, Ljava/lang/Class;->getDeclaredField(Ljava/lang/String;)Ljava/lang/reflect/Field;

                move-result-object v14

                invoke-virtual {v14, v9}, Ljava/lang/reflect/Field;->setAccessible(Z)V

                sget-object v15, Ljava/lang/Boolean;->FALSE:Ljava/lang/Boolean;

                invoke-virtual {v14, v13, v15}, Ljava/lang/reflect/Field;->set(Ljava/lang/Object;Ljava/lang/Object;)V

                new-instance v14, Lcom/samsung/android/security/keystore/AttestParameterSpec;

                iget-boolean v15, v13, Lcom/samsung/android/security/keystore/AttestParameterSpec${'$'}Builder;->mVerifiableIntegrity:Z
                """.trimIndent(),
                "new-instance v14, Lcom/samsung/android/security/keystore/AttestParameterSpec;",
            )
            replace(
                "invoke-direct {v14, v13, v15, v8, v9}, Lcom/samsung/android/security/keystore/AttestParameterSpec;-><init>([BZZLandroid/security/keystore/KeyGenParameterSpec;)V",
                "invoke-direct {v14, v13, v8, v9}, Lcom/samsung/android/security/keystore/AttestParameterSpec;-><init>([BZLandroid/security/keystore/KeyGenParameterSpec;)V",
            )
        }
        method(
            "Lcom/android/server/pm/UserManagerService;",
            "createUserInternalUncheckedNoTracing(Ljava/lang/String;Ljava/lang/String;IIZ[Ljava/lang/String;Lcom/android/server/utils/TimingsTraceAndSlog;Ljava/lang/Object;)Landroid/content/pm/UserInfo;",
        ) {
            replace(
                """
                const-class v7, Lcom/samsung/android/security/keystore/AttestParameterSpec${'$'}Builder;

                const-string/jumbo v11, "mVerifiableIntegrity"

                invoke-virtual {v7, v11}, Ljava/lang/Class;->getDeclaredField(Ljava/lang/String;)Ljava/lang/reflect/Field;

                move-result-object v7

                const/4 v11, 0x1

                invoke-virtual {v7, v11}, Ljava/lang/reflect/Field;->setAccessible(Z)V

                sget-object v11, Ljava/lang/Boolean;->FALSE:Ljava/lang/Boolean;

                invoke-virtual {v7, v6, v11}, Ljava/lang/reflect/Field;->set(Ljava/lang/Object;Ljava/lang/Object;)V

                new-instance v7, Lcom/samsung/android/security/keystore/AttestParameterSpec;

                iget-boolean v11, v6, Lcom/samsung/android/security/keystore/AttestParameterSpec${'$'}Builder;->mVerifiableIntegrity:Z
                """.trimIndent(),
                "new-instance v7, Lcom/samsung/android/security/keystore/AttestParameterSpec;",
            )
            replace(
                "invoke-direct {v7, v6, v11, v12, v0}, Lcom/samsung/android/security/keystore/AttestParameterSpec;-><init>([BZZLandroid/security/keystore/KeyGenParameterSpec;)V",
                "invoke-direct {v7, v6, v12, v0}, Lcom/samsung/android/security/keystore/AttestParameterSpec;-><init>([BZLandroid/security/keystore/KeyGenParameterSpec;)V",
            )
        }
        method("Lcom/android/server/knox/dar/DarManagerService;", "isKnoxKeyInstallable()Z") {
            replace(
                "invoke-direct {v8, v6, v2, v1, v7}, Lcom/samsung/android/security/keystore/AttestParameterSpec;-><init>([BZZLandroid/security/keystore/KeyGenParameterSpec;)V",
                "invoke-direct {v8, v6, v1, v7}, Lcom/samsung/android/security/keystore/AttestParameterSpec;-><init>([BZLandroid/security/keystore/KeyGenParameterSpec;)V",
            )
        }
        method("Lcom/android/server/knox/dar/DarManagerService;", "checkDeviceIntegrity([Ljava/security/cert/Certificate;)Z") {
            insertAfter(
                ".locals 3",
                """
                const/4 v0, 0x1

                return v0
                """.trimIndent(),
            )
        }
        method("Lcom/android/server/knox/dar/DarManagerService;", "isDeviceRootKeyInstalled()Z") {
            insertAfter(
                ".locals 10",
                """
                const/4 v0, 0x1

                return v0
                """.trimIndent(),
            )
        }
        method("Lcom/android/server/StorageManagerService;", "isRootedDevice()Z") {
            insertAfter(
                ".locals 15",
                """
                const/4 v0, 0x0

                return v0
                """.trimIndent(),
            )
        }
        method("Lcom/samsung/android/ssdid/SemSsdidManagerService;", "getSsdid()Ljava/lang/String;") {
            replace(
                "invoke-direct {v11, v0, v7, v12, v8}, Lcom/samsung/android/security/keystore/AttestParameterSpec;-><init>([BZZLandroid/security/keystore/KeyGenParameterSpec;)V",
                "invoke-direct {v11, v0, v12, v8}, Lcom/samsung/android/security/keystore/AttestParameterSpec;-><init>([BZLandroid/security/keystore/KeyGenParameterSpec;)V",
            )
        }
        change("smali_classes2/com/samsung/android/security/keystore/AttestParameterSpec${'$'}Builder.smali") {
            replace(".field public mVerifiableIntegrity:Z", "")
            replace("    iput-boolean v0, p0, Lcom/samsung/android/security/keystore/AttestParameterSpec${'$'}Builder;->mVerifiableIntegrity:Z", "")
        }
        method(
            "Lcom/samsung/android/security/keystore/AttestParameterSpec;",
            "<init>([BZZLandroid/security/keystore/KeyGenParameterSpec;)V",
        ) {
            replace(
                """
                iput-boolean p2, p0, Lcom/samsung/android/security/keystore/AttestParameterSpec;->mVerifiableIntegrity:Z

                iput-boolean p3, p0, Lcom/samsung/android/security/keystore/AttestParameterSpec;->mSAKUidRequired:Z

                iput-object p4, p0, Lcom/samsung/android/security/keystore/AttestParameterSpec;->mSpec:Landroid/security/keystore/KeyGenParameterSpec;
                """.trimIndent(),
                """
                iput-boolean p2, p0, Lcom/samsung/android/security/keystore/AttestParameterSpec;->mSAKUidRequired:Z

                iput-object p3, p0, Lcom/samsung/android/security/keystore/AttestParameterSpec;->mSpec:Landroid/security/keystore/KeyGenParameterSpec;
                """.trimIndent(),
            )
        }
        change("smali_classes2/com/samsung/android/security/keystore/AttestParameterSpec.smali") {
            replace(".field public final mVerifiableIntegrity:Z", "")
            replace(
                ".method public constructor <init>([BZZLandroid/security/keystore/KeyGenParameterSpec;)V",
                ".method public constructor <init>([BZLandroid/security/keystore/KeyGenParameterSpec;)V",
            )
        }
        method(
            "Lcom/samsung/android/security/keystore/AttestationUtils;",
            "attestKey(Lcom/samsung/android/security/keystore/AttestParameterSpec;)Ljava/lang/Iterable;",
        ) {
            replace(
                """
                iget-boolean v0, p1, Lcom/samsung/android/security/keystore/AttestParameterSpec;->mVerifiableIntegrity:Z

                const-string v2, "AttestationUtils"

                if-eqz v0, :cond_9
                """.trimIndent(),
                "const-string v2, \"AttestationUtils\"",
            )
        }
        method(
            "Lcom/samsung/android/security/keystore/AttestationUtils;",
            "generateKeyPair(Ljava/lang/String;[B)Ljava/security/KeyPair;",
        ) {
            replace(
                "invoke-direct {v0, p2, v1, v1, p1}, Lcom/samsung/android/security/keystore/AttestParameterSpec;-><init>([BZZLandroid/security/keystore/KeyGenParameterSpec;)V",
                "invoke-direct {v0, p2, v1, p1}, Lcom/samsung/android/security/keystore/AttestParameterSpec;-><init>([BZLandroid/security/keystore/KeyGenParameterSpec;)V",
            )
        }
    }
}

private fun monotypeMod() = samsungGeneralMod(
    id = "monotype",
    title = "Allow custom flipfonts",
    description = "Bypasses Samsung Monotype font validation in Settings so third-party font APKs remain selectable.",
) {
    apkJarPatch("settings-allow-custom-fonts", Partition.SYSTEM, "system/priv-app/SecSettings/SecSettings.apk") {
        method(
            "Lcom/samsung/android/settings/display/SecDisplayUtils;",
            "isInvalidFont(Landroid/content/Context;Ljava/lang/String;)Z",
        ) {
            insertAfter(
                ".locals 17",
                """
                const/4 v0, 0x0

                return v0
                """.trimIndent(),
            )
        }
    }
}

private fun pinConfirmMod() = samsungGeneralMod(
    id = "pinconfirm",
    title = "4-digit PIN auto-confirm",
    description = "Lowers Samsung's minimum auto-confirm PIN length from 6 digits to 4 digits.",
) {
    apkJarPatch("services-pin-confirm-4", Partition.SYSTEM, "system/framework/services.jar") {
        method("Lcom/android/server/locksettings/LockSettingsService;", "refreshStoredPinLength(I)Z") {
            replace("const/4 v0, 0x6", "const/4 v0, 0x4")
        }
        method(
            "Lcom/android/server/locksettings/SyntheticPasswordManager;",
            "createLskfBasedProtector(Landroid/service/gatekeeper/IGateKeeperService;Lcom/android/internal/widget/LockscreenCredential;JLcom/android/internal/widget/LockscreenCredential;Lcom/android/server/locksettings/SyntheticPasswordManager${'$'}SyntheticPassword;I)J",
        ) {
            replace("const/4 v12, 0x6", "const/4 v12, 0x4")
        }
    }
    apkJarPatch("settings-pin-confirm-4", Partition.SYSTEM, "system/priv-app/SecSettings/SecSettings.apk") {
        method("Lcom/android/settings/password/ChooseLockPassword${'$'}ChooseLockPasswordFragment;", "handleNext${'$'}2()V") {
            replace("const/4 v4, 0x6", "const/4 v4, 0x4")
        }
        method("Lcom/android/settings/password/ChooseLockPassword${'$'}ChooseLockPasswordFragment;", "setAutoPinConfirmOption(IZ)V") {
            replace("const/4 p2, 0x6", "const/4 p2, 0x4")
        }
    }
}

private fun propHideSamsungMod() = samsungGeneralMod(
    id = "prophide",
    title = "Boot property spoofing (PropHide)",
    description = "Installs prophide init service, rezetprop, and SELinux domain rules to spoof verified-boot properties.",
    assets = mapOf(
        "assets/prophide.rc" to "assets/prophide/prophide.rc",
        "assets/prophide.sh" to "assets/prophide/prophide.sh",
        "assets/rezetprop" to "assets/prophide/rezetprop",
    ),
) {
    copy("prophide-rc", "assets/prophide.rc", Partition.SYSTEM, "system/etc/init/prophide.rc", metadata = SYSTEM_FILE_METADATA)
    copy(
        "prophide-sh",
        "assets/prophide.sh",
        Partition.SYSTEM,
        "system/bin/prophide.sh",
        metadata = SYSTEM_EXEC_METADATA.copy(label = "u:object_r:prophide_exec:s0"),
    )
    copy(
        "prophide-rezetprop",
        "assets/rezetprop",
        Partition.SYSTEM,
        "system/bin/rezetprop",
        metadata = SYSTEM_EXEC_METADATA.copy(label = "u:object_r:init_exec:s0"),
    )
    listOf(
        "(typeattributeset domain (adbd " to "prophide",
        "(typeattributeset file_type (adbd_exec " to "prophide_exec",
        "(typeattributeset exec_type (adbd_exec " to "prophide_exec",
        "(typeattributeset system_file_type (adbd_exec " to "prophide_exec",
    ).forEachIndexed { index, (prefix, type) ->
        textPatch(
            "prophide-attr-$index",
            Partition.SYSTEM,
            "system/etc/selinux/plat_sepolicy.cil",
            prefix,
            literal("${prefix}$type "),
            expectedSha256 = "",
        )
    }
    textPatch(
        "prophide-init-exec-ueventd",
        Partition.SYSTEM,
        "system/etc/selinux/plat_sepolicy.cil",
        """
        (allow init init_exec (file (read getattr map execute open)))
        (allow init ueventd (process (transition)))
        """.trimIndent(),
        literal(
            """
        (allow init init_exec (file (read getattr map execute open execute_no_trans)))
        (allow init ueventd (process (transition)))
            """.trimIndent(),
        ),
        expectedSha256 = "",
    )
    textPatch(
        "prophide-init-exec-vendor",
        Partition.SYSTEM,
        "system/etc/selinux/plat_sepolicy.cil",
        """
        (allow init init_exec (file (read getattr map execute open)))
        (allow init vendor_init (process (transition)))
        """.trimIndent(),
        literal(
            """
        (allow init init_exec (file (read getattr map execute open execute_no_trans)))
        (allow init vendor_init (process (transition)))
            """.trimIndent(),
        ),
        expectedSha256 = "",
    )
    textPatch(
        "prophide-sepolicy",
        Partition.SYSTEM,
        "system/etc/selinux/plat_sepolicy.cil",
        "(typeattributeset system_and_vendor_property_type ((and (system_property_type) (vendor_property_type))))",
        literal(
            """
        (typeattributeset system_and_vendor_property_type ((and (system_property_type) (vendor_property_type))))
        ; Added by samsung-a16-prophide
        (type prophide)
        (roletype object_r prophide)
        (type prophide_exec)
        (roletype object_r prophide_exec)
        (typetransition init prophide_exec process prophide)
        (allow init prophide (process (transition noatsecure rlimitinh siginh)))
        (allow init prophide (fd (use)))
        (typetransition prophide init_exec process init)
        (allow prophide init (process (transition noatsecure rlimitinh siginh)))
        (allow prophide block_device (blk_file (read open getattr ioctl)))
        (allow prophide emmcblk_device (blk_file (read open getattr ioctl)))
        (allow init prophide_exec (file (read open execute getattr map)))
        (allow prophide init_exec (file (read open execute getattr map)))
        (allow prophide shell_exec (file (read open execute getattr map execute_no_trans)))
        (allow prophide system_file (file (read open execute getattr map execute_no_trans)))
        (allow prophide toolbox_exec (file (read open execute getattr map execute_no_trans)))
        (allow prophide prophide_exec (file (entrypoint read open execute getattr map)))
            """.trimIndent(),
        ),
        expectedSha256 = "",
    )
}

private fun samsungPropsAndFloatingHooksMod(files: File) = samsungGeneralMod(
    id = "samsung-hooks",
    title = "SamsungProps, FloatingFeature, GPhotos & HideDevStatus hooks",
    description = "Installs LTI SamsungPropsHooks, FloatingFeatureHooks, GPhotosUtils, and HideDevStatusUtils into framework.jar.",
) {
    apkJarPatch("framework-samsung-hooks", Partition.SYSTEM, "system/framework/framework.jar") {
        addSmali(File(files, "settings/framework.jar"))
        method("Landroid/app/Instrumentation;", "newApplication(Ljava/lang/Class;Landroid/content/Context;)Landroid/app/Application;") {
            insertAfter(
                "invoke-virtual {p0, p1}, Landroid/app/Application;->attach(Landroid/content/Context;)V",
                "invoke-static {p1}, Lio/lti/SamsungPropsHooks;->init(Landroid/content/Context;)V",
            )
        }
        method(
            "Landroid/app/Instrumentation;",
            "newApplication(Ljava/lang/ClassLoader;Ljava/lang/String;Landroid/content/Context;)Landroid/app/Application;",
        ) {
            insertAfter(
                "invoke-virtual {p0, p3}, Landroid/app/Application;->attach(Landroid/content/Context;)V",
                "invoke-static {p3}, Lio/lti/SamsungPropsHooks;->init(Landroid/content/Context;)V",
            )
        }
        method("Landroid/os/SemSystemProperties;", "get(Ljava/lang/String;)Ljava/lang/String;") {
            replace(
                """
                .locals 0

                invoke-static {p0}, Landroid/os/SystemProperties;->get(Ljava/lang/String;)Ljava/lang/String;
                """.trimIndent(),
                """
                .locals 1

                invoke-static {p0}, Lio/lti/SamsungPropsHooks;->onSystemPropertiesGet(Ljava/lang/String;)Ljava/lang/String;

                move-result-object v0

                if-eqz v0, :cond_lti_sph_get

                return-object v0

                :cond_lti_sph_get
                invoke-static {p0}, Landroid/os/SystemProperties;->get(Ljava/lang/String;)Ljava/lang/String;
                """.trimIndent(),
            )
        }
        method("Lcom/samsung/android/feature/SemFloatingFeature;", "getBoolean(Ljava/lang/String;)Z") {
            insertAfter(
                ".locals 1",
                """
                invoke-static {p1}, Lio/lti/FloatingFeatureHooks;->onGetBoolean(Ljava/lang/String;)Ljava/lang/Boolean;

                move-result-object v0

                if-eqz v0, :cond_lti_ff_b1

                invoke-virtual {v0}, Ljava/lang/Boolean;->booleanValue()Z

                move-result v0

                return v0

                :cond_lti_ff_b1
                """.trimIndent(),
            )
        }
        method("Lcom/samsung/android/feature/SemFloatingFeature;", "getBoolean(Ljava/lang/String;Z)Z") {
            insertAfter(
                ".locals 2",
                """
                invoke-static {p1}, Lio/lti/FloatingFeatureHooks;->onGetBoolean(Ljava/lang/String;)Ljava/lang/Boolean;

                move-result-object v0

                if-eqz v0, :cond_lti_ff_b2

                invoke-virtual {v0}, Ljava/lang/Boolean;->booleanValue()Z

                move-result v0

                return v0

                :cond_lti_ff_b2
                """.trimIndent(),
            )
        }
        method("Lcom/samsung/android/feature/SemFloatingFeature;", "getInt(Ljava/lang/String;)I") {
            insertAfter(
                ".locals 1",
                """
                invoke-static {p1}, Lio/lti/FloatingFeatureHooks;->onGetInt(Ljava/lang/String;)Ljava/lang/Integer;

                move-result-object v0

                if-eqz v0, :cond_lti_ff_i1

                invoke-virtual {v0}, Ljava/lang/Integer;->intValue()I

                move-result v0

                return v0

                :cond_lti_ff_i1
                """.trimIndent(),
            )
        }
        method("Lcom/samsung/android/feature/SemFloatingFeature;", "getInt(Ljava/lang/String;I)I") {
            insertAfter(
                ".locals 2",
                """
                invoke-static {p1}, Lio/lti/FloatingFeatureHooks;->onGetInt(Ljava/lang/String;)Ljava/lang/Integer;

                move-result-object v0

                if-eqz v0, :cond_lti_ff_i2

                invoke-virtual {v0}, Ljava/lang/Integer;->intValue()I

                move-result v0

                return v0

                :cond_lti_ff_i2
                """.trimIndent(),
            )
        }
        method("Lcom/samsung/android/feature/SemFloatingFeature;", "getString(Ljava/lang/String;)Ljava/lang/String;") {
            insertAfter(
                ".locals 1",
                """
                invoke-static {p1}, Lio/lti/FloatingFeatureHooks;->onGetString(Ljava/lang/String;)Ljava/lang/String;

                move-result-object v0

                if-eqz v0, :cond_lti_ff_s1

                return-object v0

                :cond_lti_ff_s1
                """.trimIndent(),
            )
        }
        method("Lcom/samsung/android/feature/SemFloatingFeature;", "getString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;") {
            insertAfter(
                ".locals 2",
                """
                invoke-static {p1}, Lio/lti/FloatingFeatureHooks;->onGetString(Ljava/lang/String;)Ljava/lang/String;

                move-result-object v0

                if-eqz v0, :cond_lti_ff_s2

                return-object v0

                :cond_lti_ff_s2
                """.trimIndent(),
            )
        }
        method("Landroid/app/ApplicationPackageManager;", "hasSystemFeature(Ljava/lang/String;I)Z") {
            insertAfter(
                ".locals 2",
                """
                invoke-static {p1}, Lio/lti/GPhotosUtils;->hasSystemFeature(Ljava/lang/String;)Z

                move-result v0

                if-eqz v0, :cond_lti_gp

                const/4 v0, 0x1

                return v0

                :cond_lti_gp
                """.trimIndent(),
            )
        }
        method(
            "Landroid/provider/Settings${'$'}Global;",
            "getStringForUser(Landroid/content/ContentResolver;Ljava/lang/String;I)Ljava/lang/String;",
        ) {
            replace(".locals 3", ".locals 4")
            insertBefore(
                """
                sget-object v0, Landroid/provider/Settings${'$'}Global;->sNameValueCache:Landroid/provider/Settings${'$'}NameValueCache;

                invoke-virtual {v0, p0, p1, p2}, Landroid/provider/Settings${'$'}NameValueCache;->getStringForUser(Landroid/content/ContentResolver;Ljava/lang/String;I)Ljava/lang/String;
                """.trimIndent(),
                """
                invoke-virtual {p0}, Landroid/content/ContentResolver;->getPackageName()Ljava/lang/String;

                move-result-object v3

                invoke-static {p0, v3, p1}, Lio/lti/HideDevStatusUtils;->shouldHideDevStatus(Landroid/content/ContentResolver;Ljava/lang/String;Ljava/lang/String;)Z

                move-result v3

                if-eqz v3, :cond_lti_hds

                const-string v0, "0"

                return-object v0

                :cond_lti_hds
                """.trimIndent(),
            )
        }
    }
}

private fun settingsTweaksMod() = samsungGeneralMod(
    id = "settings-tweaks",
    title = "System & Settings ROM tweaks (UN1CA Settings backend)",
    description = "Enables runtime controls for secure windows, app downgrade, target SDK bypass, capture detection, ASKS, MultiSound unlimited apps, One UI minor version, and real device model display.",
) {
    apkJarPatch("services-settings-tweaks", Partition.SYSTEM, "system/framework/services.jar") {
        method("Lcom/android/server/wm/WindowManagerService${'$'}SettingsObserver;", "<init>(Lcom/android/server/wm/WindowManagerService;)V") {
            replace(
                """
                const-string/jumbo v7, "disable_secure_windows"

                invoke-static {v7}, Landroid/provider/Settings${'$'}Secure;->getUriFor(Ljava/lang/String;)Landroid/net/Uri;
                """.trimIndent(),
                """
                const-string/jumbo v7, "unica_secure_ss"

                invoke-static {v7}, Landroid/provider/Settings${'$'}System;->getUriFor(Ljava/lang/String;)Landroid/net/Uri;
                """.trimIndent(),
            )
        }
        method("Lcom/android/server/wm/WindowManagerService${'$'}SettingsObserver;", "updateDisableSecureWindows()V") {
            replace(
                """
                const-string/jumbo v0, "ro.debuggable"

                const/4 v1, 0x0

                invoke-static {v0, v1}, Landroid/os/SystemProperties;->getBoolean(Ljava/lang/String;Z)Z

                move-result v0

                if-nez v0, :cond_0

                goto :goto_0

                :cond_0
                :try_start_0
                iget-object v0, p0, Lcom/android/server/wm/WindowManagerService${'$'}SettingsObserver;->this${'$'}0:Lcom/android/server/wm/WindowManagerService;

                iget-object v0, v0, Lcom/android/server/wm/WindowManagerService;->mContext:Landroid/content/Context;

                invoke-virtual {v0}, Landroid/content/Context;->getContentResolver()Landroid/content/ContentResolver;

                move-result-object v0

                const-string/jumbo v2, "disable_secure_windows"

                invoke-static {v0, v2, v1}, Landroid/provider/Settings${'$'}Secure;->getIntForUser(Landroid/content/ContentResolver;Ljava/lang/String;I)I

                move-result v0
                :try_end_0
                .catch Landroid/provider/Settings${'$'}SettingNotFoundException; {:try_start_0 .. :try_end_0} :catch_0

                if-eqz v0, :cond_1

                const/4 v1, 0x1

                :catch_0
                :cond_1
                """.trimIndent(),
                """
                iget-object v0, p0, Lcom/android/server/wm/WindowManagerService${'$'}SettingsObserver;->this${'$'}0:Lcom/android/server/wm/WindowManagerService;

                iget-object v0, v0, Lcom/android/server/wm/WindowManagerService;->mContext:Landroid/content/Context;

                invoke-virtual {v0}, Landroid/content/Context;->getContentResolver()Landroid/content/ContentResolver;

                move-result-object v0

                const/4 v1, 0x0

                const-string/jumbo v2, "unica_secure_ss"

                invoke-static {v0, v2, v1}, Landroid/provider/Settings${'$'}System;->getInt(Landroid/content/ContentResolver;Ljava/lang/String;I)I

                move-result v0

                if-eqz v0, :cond_1

                const/4 v1, 0x1

                :cond_1
                """.trimIndent(),
            )
        }
        method(
            "Lcom/android/server/pm/PackageManagerService;",
            "verifyReplacingVersionCode(Landroid/content/pm/PackageInfoLite;JI)Landroid/util/Pair;",
        ) {
            insertAfter(
                """
                invoke-static {v3, v0}, Lcom/android/server/pm/PackageManagerServiceUtils;->isDowngradePermitted(IZ)Z

                move-result v0
                :try_end_2
                .catchall {:try_start_2 .. :try_end_2} :catchall_0

                if-nez v0, :cond_b
                """.trimIndent(),
                """
                iget-object v0, v2, Lcom/android/server/pm/InstallPackageHelper;->mContext:Landroid/content/Context;

                invoke-virtual {v0}, Landroid/content/Context;->getContentResolver()Landroid/content/ContentResolver;

                move-result-object v0

                const-string v3, "unica_allow_downgrade"

                const/4 v4, 0x0

                invoke-static {v0, v3, v4}, Landroid/provider/Settings${'$'}System;->getInt(Landroid/content/ContentResolver;Ljava/lang/String;I)I

                move-result v0

                if-nez v0, :cond_b
                """.trimIndent(),
            )
        }
        method(
            "Lcom/android/server/pm/InstallPackageHelper;",
            "preparePackage(Lcom/android/server/pm/InstallRequest;)V",
        ) {
            replace(
                """
                :cond_15
                move v0, v9
                """.trimIndent(),
                """
                :cond_15
                iget-object v0, v1, Lcom/android/server/pm/InstallPackageHelper;->mContext:Landroid/content/Context;

                invoke-virtual {v0}, Landroid/content/Context;->getContentResolver()Landroid/content/ContentResolver;

                move-result-object v0

                const-string v14, "unica_allow_sdkbypass"

                invoke-static {v0, v14, v9}, Landroid/provider/Settings${'$'}System;->getInt(Landroid/content/ContentResolver;Ljava/lang/String;I)I

                move-result v0

                if-eqz v0, :cond_lti_sdk_bypass

                move/from16 v0, v25

                goto :goto_11

                :cond_lti_sdk_bypass
                move v0, v9
                """.trimIndent(),
            )
        }
        method(
            "Lcom/android/server/wm/ScreenRecordingCallbackController;",
            "dispatchCallbacks(Landroid/util/ArraySet;Z)V",
        ) {
            insertAfter(
                ".locals 5",
                """
                iget-object v0, p0, Lcom/android/server/wm/ScreenRecordingCallbackController;->mWms:Lcom/android/server/wm/WindowManagerService;

                iget-object v0, v0, Lcom/android/server/wm/WindowManagerService;->mContext:Landroid/content/Context;

                invoke-virtual {v0}, Landroid/content/Context;->getContentResolver()Landroid/content/ContentResolver;

                move-result-object v0

                const-string v1, "unica_ss_detection"

                const/4 v2, 0x0

                invoke-static {v0, v1, v2}, Landroid/provider/Settings${'$'}System;->getInt(Landroid/content/ContentResolver;Ljava/lang/String;I)I

                move-result v0

                if-eqz v0, :cond_lti_src_disp

                const/4 p2, 0x0

                :cond_lti_src_disp
                """.trimIndent(),
            )
        }
        method(
            "Lcom/android/server/wm/WindowManagerService;",
            "notifyScreenshotListeners(I)Ljava/util/List;",
        ) {
            insertAfter(
                """
                invoke-virtual {p0, v0, v1, v2}, Lcom/android/server/wm/WindowManagerService;->checkCallingPermission${'$'}1(Ljava/lang/String;Ljava/lang/String;Z)Z

                move-result v0

                if-eqz v0, :cond_1
                """.trimIndent(),
                """
                iget-object v0, p0, Lcom/android/server/wm/WindowManagerService;->mContext:Landroid/content/Context;

                invoke-virtual {v0}, Landroid/content/Context;->getContentResolver()Landroid/content/ContentResolver;

                move-result-object v0

                const-string v1, "unica_ss_detection"

                const/4 v3, 0x0

                invoke-static {v0, v1, v3}, Landroid/provider/Settings${'$'}System;->getInt(Landroid/content/ContentResolver;Ljava/lang/String;I)I

                move-result v0

                if-eqz v0, :cond_lti_ss_notify

                invoke-static {}, Ljava/util/Collections;->emptyList()Ljava/util/List;

                move-result-object p0

                return-object p0

                :cond_lti_ss_notify
                """.trimIndent(),
            )
        }
        method(
            "Lcom/android/server/wm/WindowManagerService;",
            "registerScreenRecordingCallback(Landroid/window/IScreenRecordingCallback;)Z",
        ) {
            insertAfter(
                "invoke-virtual {p0}, Landroid/view/IWindowManager${'$'}Stub;->registerScreenRecordingCallback_enforcePermission()V",
                """
                iget-object v2, p0, Lcom/android/server/wm/WindowManagerService;->mContext:Landroid/content/Context;

                invoke-virtual {v2}, Landroid/content/Context;->getContentResolver()Landroid/content/ContentResolver;

                move-result-object v2

                const-string v3, "unica_ss_detection"

                invoke-static {v2, v3, v1}, Landroid/provider/Settings${'$'}System;->getInt(Landroid/content/ContentResolver;Ljava/lang/String;I)I

                move-result v2

                if-eqz v2, :cond_lti_ss_reg

                return v1

                :cond_lti_ss_reg
                """.trimIndent(),
            )
        }
        method(
            "Lcom/android/server/asks/ASKSManagerService;",
            "getUnknownAppsDataFromXML(ILjava/util/ArrayList;Ljava/util/HashMap;Z)V",
        ) {
            replace(
                """
                const-string/jumbo v7, "ro.build.official.release"

                const-string/jumbo v8, "false"

                invoke-static {v7, v8}, Landroid/os/SystemProperties;->get(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

                move-result-object v7

                const-string/jumbo v8, "true"
                """.trimIndent(),
                """
                const-string/jumbo v7, "persist.sys.unica.asks"

                const-string/jumbo v8, "true"

                invoke-static {v7, v8}, Landroid/os/SystemProperties;->get(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

                move-result-object v7
                """.trimIndent(),
            )
        }
        method("Lcom/android/server/asks/ASKSManagerService;", "refreshInstalledUnknownList_NEW()V") {
            replace(
                """
                const-string/jumbo v0, "ro.build.official.release"

                const-string/jumbo v2, "false"

                invoke-static {v0, v2}, Landroid/os/SystemProperties;->get(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

                move-result-object v0

                const-string/jumbo v2, "true"
                """.trimIndent(),
                """
                const-string/jumbo v0, "persist.sys.unica.asks"

                const-string/jumbo v2, "true"

                invoke-static {v0, v2}, Landroid/os/SystemProperties;->get(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

                move-result-object v0
                """.trimIndent(),
            )
        }
        method(
            "Lcom/android/server/asks/ASKSManagerService;",
            "verifyASKStokenForPackage(Ljava/lang/String;Ljava/lang/String;J[Landroid/content/pm/Signature;Ljava/lang/String;Ljava/lang/String;Z)I",
        ) {
            replace(
                """
                const-string/jumbo v1, "ro.build.official.release"

                invoke-static {v1}, Landroid/os/SystemProperties;->get(Ljava/lang/String;)Ljava/lang/String;

                move-result-object v1

                const-string/jumbo v14, "true"
                """.trimIndent(),
                """
                const-string/jumbo v1, "persist.sys.unica.asks"

                const-string/jumbo v14, "true"

                invoke-static {v1, v14}, Landroid/os/SystemProperties;->get(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

                move-result-object v1
                """.trimIndent(),
            )
        }
    }
    apkJarPatch("multisound-unlimited", Partition.SYSTEM, "system/priv-app/MultiSoundSetting/MultiSoundSetting.apk") {
        method(
            "Lcom/samsung/android/setting/multisound/view/fragment/SelectMultipleAppsFragment;",
            "updateCheckState()V",
        ) {
            replace("const/4 v2, 0x5", "const/16 v2, 0x7fff")
        }
        method(
            "Lcom/samsung/android/setting/multisound/view/fragment/SelectMultipleAppsFragment;",
            "updatePreferenceChange(Ljava/lang/String;Ljava/lang/Object;)V",
        ) {
            replace("const/4 p2, 0x5", "const/16 p2, 0x7fff")
        }
    }
    apkJarPatch("secsettings-tweaks", Partition.SYSTEM, "system/priv-app/SecSettings/SecSettings.apk") {
        method(
            "Lcom/samsung/android/settings/softwareupdate/SoftwareUpdateUtils;",
            "isOTAUpgradeAllowed(Landroid/content/Context;)Z",
        ) {
            insertAfter(
                ".locals 3",
                """
                const/4 v0, 0x0

                return v0
                """.trimIndent(),
            )
        }
        method(
            "Lcom/samsung/android/settings/deviceinfo/softwareinfo/OneUIVersionPreferenceController;",
            "isDeviceWithMicroVersion()Z",
        ) {
            replace("move-result p0", "const/4 p0, 0x1")
        }
        method(
            "Lcom/samsung/android/settings/deviceinfo/aboutphone/ModelNameGetter;",
            "getModelName()Ljava/lang/String;",
        ) {
            replace(
                "const-string/jumbo v2, \"ro.product.model\"",
                "const-string/jumbo v2, \"ro.boot.em.model\"",
            )
        }
    }
}

private fun pifSamsungMod(files: File) = samsungGeneralMod(
    id = "pif",
    title = "Play Integrity hooks (Samsung)",
    description = "Installs LTI PlayIntegrityHooks across framework Instrumentation/AndroidKeyStoreSpi and ActivityTaskManagerService.",
) {
    apkJarPatch("framework-pif", Partition.SYSTEM, "system/framework/framework.jar") {
        addSmali(File(files, "pif/framework.jar"))
        method("Landroid/app/Instrumentation;", "newApplication(Ljava/lang/Class;Landroid/content/Context;)Landroid/app/Application;") {
            insertBefore(
                "return-object p0",
                "invoke-static {p1}, Lio/lti/PlayIntegrityHooks;->setProps(Landroid/content/Context;)V",
            )
        }
        method(
            "Landroid/app/Instrumentation;",
            "newApplication(Ljava/lang/ClassLoader;Ljava/lang/String;Landroid/content/Context;)Landroid/app/Application;",
        ) {
            insertBefore(
                "return-object p0",
                "invoke-static {p3}, Lio/lti/PlayIntegrityHooks;->setProps(Landroid/content/Context;)V",
            )
        }
        method(
            "Landroid/security/keystore2/AndroidKeyStoreSpi;",
            "engineGetCertificateChain(Ljava/lang/String;)[Ljava/security/cert/Certificate;",
        ) {
            insertAfter(
                ".locals 4",
                "invoke-static {}, Lio/lti/PlayIntegrityHooks;->onEngineGetCertificateChain()V",
            )
        }
    }
    apkJarPatch("services-pif", Partition.SYSTEM, "system/framework/services.jar") {
        method(
            "Lcom/android/server/wm/ActivityTaskManagerService;",
            "getFocusedRootTaskInfo()Landroid/app/ActivityTaskManager${'$'}RootTaskInfo;",
        ) {
            insertBefore(
                """
                const-string/jumbo v0, "getFocusedRootTaskInfo()"

                invoke-static {v0}, Lcom/android/server/wm/ActivityTaskManagerService;->enforceTaskPermission(Ljava/lang/String;)V
                """.trimIndent(),
                """
                iget-object v0, p0, Lcom/android/server/wm/ActivityTaskManagerService;->mContext:Landroid/content/Context;

                invoke-static {v0}, Lio/lti/PlayIntegrityHooks;->shouldBypassTaskPermission(Landroid/content/Context;)Z

                move-result v0

                if-nez v0, :cond_lti_pif_grt
                """.trimIndent(),
            )
            insertAfter(
                "invoke-static {v0}, Lcom/android/server/wm/ActivityTaskManagerService;->enforceTaskPermission(Ljava/lang/String;)V",
                ":cond_lti_pif_grt",
            )
        }
        method(
            "Lcom/android/server/wm/ActivityTaskManagerService;",
            "registerTaskStackListener(Landroid/app/ITaskStackListener;)V",
        ) {
            insertBefore(
                """
                const-string/jumbo v0, "registerTaskStackListener()"

                invoke-static {v0}, Lcom/android/server/wm/ActivityTaskManagerService;->enforceTaskPermission(Ljava/lang/String;)V
                """.trimIndent(),
                """
                iget-object v0, p0, Lcom/android/server/wm/ActivityTaskManagerService;->mContext:Landroid/content/Context;

                invoke-static {v0}, Lio/lti/PlayIntegrityHooks;->shouldBypassTaskPermission(Landroid/content/Context;)Z

                move-result v0

                if-nez v0, :cond_lti_pif_rts
                """.trimIndent(),
            )
            insertAfter(
                "invoke-static {v0}, Lcom/android/server/wm/ActivityTaskManagerService;->enforceTaskPermission(Ljava/lang/String;)V",
                ":cond_lti_pif_rts",
            )
        }
    }
}

private fun tweaksExtraMod() = samsungGeneralMod(
    id = "tweaks",
    title = "UN1CA system/UI tweaks (compaction, haptics, sensors toggle, dex2oat64)",
    description = "Disables cached app compaction, fixes PowerManager haptics for DC motors, removes confirmation dialog on Sensors Off QS tile, and enables dalvik.vm.dex2oat64.enabled.",
) {
    propertyPatch("vendor-dex2oat64", Partition.VENDOR, "build.prop", "dalvik.vm.dex2oat64.enabled", literal("true"))
    apkJarPatch("services-tweaks", Partition.SYSTEM, "system/framework/services.jar") {
        change("smali/com/android/server/am/CachedAppOptimizer.smali") {
            replace(".field static final DEFAULT_USE_COMPACTION:Z = true", ".field static final DEFAULT_USE_COMPACTION:Z = false")
        }
        method("Lcom/android/server/am/CachedAppOptimizer;", "updateUseCompaction()V") {
            replace("const/4 v0, 0x1", "const/4 v0, 0x0")
        }
        method(
            "Lcom/android/server/vibrator/HapticFeedbackVibrationProvider;",
            "getVibrationForHapticFeedback(I)Landroid/os/VibrationEffect;",
        ) {
            insertAfter(
                "if-eqz p0, :cond_1",
                """
                const/16 v0, 0x2713

                if-eq p0, v0, :cond_1
                """.trimIndent(),
            )
        }
    }
    apkJarPatch("systemui-sensors-toggle-direct", Partition.SYSTEM_EXT, "priv-app/SystemUI/SystemUI.apk") {
        method("Lcom/android/systemui/qs/tiles/SensorPrivacyToggleTile;", "toggleTileState()V") {
            insertAfter(
                ".locals 7",
                """
                iget-object v0, p0, Lcom/android/systemui/qs/tiles/SensorPrivacyToggleTile;->mSensorPrivacyController:Lcom/android/systemui/statusbar/policy/IndividualSensorPrivacyController;

                check-cast v0, Lcom/android/systemui/statusbar/policy/IndividualSensorPrivacyControllerImpl;

                const/4 v1, 0x1

                invoke-virtual {p0}, Lcom/android/systemui/qs/tiles/SensorPrivacyToggleTile;->getSensorId()I

                move-result v2

                invoke-virtual {p0}, Lcom/android/systemui/qs/tiles/SensorPrivacyToggleTile;->getSensorId()I

                move-result p0

                invoke-virtual {v0, p0}, Lcom/android/systemui/statusbar/policy/IndividualSensorPrivacyControllerImpl;->isSensorBlocked(I)Z

                move-result p0

                xor-int/2addr p0, v1

                invoke-virtual {v0, v1, v2, p0}, Lcom/android/systemui/statusbar/policy/IndividualSensorPrivacyControllerImpl;->setSensorBlocked(IIZ)V

                return-void
                """.trimIndent(),
            )
        }
    }
}

private fun bootSoundRcMod() = samsungGeneralMod(
    id = "bootsound-rc",
    title = "UN1CA powersnd init service",
    description = "Installs UN1CA /system/etc/init/powersnd.rc boot-sound service definition.",
    assets = mapOf("assets/powersnd.rc" to "assets/samsung/etc/init/powersnd.rc"),
) {
    copy("copy-powersnd-rc", "assets/powersnd.rc", Partition.SYSTEM, "system/etc/init/powersnd.rc", metadata = SYSTEM_FILE_METADATA)
}
