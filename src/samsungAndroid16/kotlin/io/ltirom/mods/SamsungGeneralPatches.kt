package io.ltirom.mods

import org.ide.lti.core.model.plugin.FileMetadata
import org.ide.lti.sdk.patchmod.Partition
import org.ide.lti.sdk.patchmod.literal

private const val AOSP_PLATFORM_SIGNATURE_HEX =
    "308204a830820390a003020102020900b3998086d056cffa300d06092a864886f70d0101050500308194310b3009060355040613025553311330110603550408130a43616c69666f726e6961311630140603550407130d4d6f756e7461696e20566965773110300e060355040a1307416e64726f69643110300e060355040b1307416e64726f69643110300e06035504031307416e64726f69643122302006092a864886f70d0109011613616e64726f696440616e64726f69642e636f6d301e170d3038303431353232343035305a170d3335303930313232343035305a308194310b3009060355040613025553311330110603550408130a43616c69666f726e6961311630140603550407130d4d6f756e7461696e20566965773110300e060355040a1307416e64726f69643110300e060355040b1307416e64726f69643110300e06035504031307416e64726f69643122302006092a864886f70d0109011613616e64726f696440616e64726f69642e636f6d30820120300d06092a864886f70d01010105000382010d00308201080282010100d6931904dec60b24b1edc762e0d9d8253e3ecd6ceb1de2ff068ca8e8bca8cd6bd3786ea70aa76ce602b7c12d84611ef5488b8de99b31356e8355ec3e9b555387481d69191a26c675372eb5d4cf24604ee32fe3ee36e739be8c2a6be1bfdf2f0d4ff8e9ee5fcdf5bf4510786416f9fb89f3f2dd96272e3e1240a0e54f2bf3743513df488a35bc8fd3bc3a39b6ddfd372c79d4b4edbb9fb4648441491ba8d10588ff36f5fbcb6d9700e89c947cc332807020a76d72be54fc932ea2df802c0863a5f6f3ad870f4ad187bb06e14554d9aa90c9f01aa28e44efae07e4bdbf5bb2e24d1fb17c32524f3c86188641ab286d1601b95f3c8c973e558cf79f03dc348bb6e1b2d56e75020103a381fc3081f9301d0603551d0e04160414485900563d272c46ae118605a47419ac09ca8c113081c90603551d230481c13081be8014485900563d272c46ae118605a47419ac09ca8c11a1819aa48197308194310b3009060355040613025553311330110603550408130a43616c69666f726e6961311630140603550407130d4d6f756e7461696e20566965773110300e060355040a1307416e64726f69643110300e060355040b1307416e64726f69643110300e06035504031307416e64726f69643122302006092a864886f70d0109011613616e64726f696440616e64726f69642e636f6d820900b3998086d056cffa300c0603551d13040530030101ff300d06092a864886f70d01010505000382010100aa2cb1598431b046f7b5c9f15a2d05a0b3dd2d7f631ea0be5d18c26d069ebbd54090801f3f1d8c6626ae4eb7e3190f32e1080b857e9b5086a07621e4a051d118aa3fd4e2d31ef4c61aa5c83cb5a9fe7ad4aa7e863f544f08d6c758bf9a49c96ef7c07907cf3bd884c14e972f4ba23d311eb3452dbfe953df8722e5f58ac009a29f085437c664a5b11fb339fe85cb4911146a9ec562db71ed68e11b1e63b47f3cb8821242084d7eb5c1b8940e71eb7bb6312d42cb69185235cc5c537e2ea3fb54f50d51eb8cb6f69c25596ea2f2e4fc31231b3ae3a82f1df358341d75c813c0fbba12529354fb861b9be56540d97f457063210b76832c62bf432db8c362e483538cb8b1b357"

private val PATCH_FILE_METADATA = FileMetadata(uid = 0, gid = 0, mode = "0644", label = "u:object_r:system_file:s0")

/** UN1CA deterministic system/vendor patches (`unica/patches`) scoped to Samsung Android 16 (`essi`). */
internal fun samsungGeneralPatches(): List<Mod> = listOf(
    romPropsPatch(),
    signaturePatch(),
    miscsExtraPatch(),
    adbDebugPatch(),
    cameraMetadataModelPatch(),
    vulkanRcPatch(),
    debloatPatch(),
)

private fun romPropsPatch() = samsungGeneralMod(
    id = "patch-rom-props",
    title = "UN1CA ROM identity & fingerprint properties",
    description = "Registers ro.unica.* property contexts, adds ro.unica.fingerprint to PackagePartitions.FINGERPRINT, and sets ro.unica.version/device.",
) {
    propertyPatch("prop-unica-version", Partition.SYSTEM, "system/build.prop", "ro.unica.version", literal("1.0.0-lti"))
    propertyPatch("prop-unica-device", Partition.SYSTEM, "system/build.prop", "ro.unica.device", literal("generic"))
    textPatch(
        id = "plat-property-contexts-unica",
        partition = Partition.SYSTEM,
        path = "system/etc/selinux/plat_property_contexts",
        context = "#line 1 \"out/soong/.intermediates/system/sepolicy/contexts/plat_property_contexts/android_common/newline\"\n\n#line 1 \"system/sepolicy/private/property_contexts\"",
        replacement = literal(
            """
            #line 1 "out/soong/.intermediates/system/sepolicy/contexts/plat_property_contexts/android_common/newline"
            ro.unica.version u:object_r:build_prop:s0 exact string
            ro.unica.timestamp u:object_r:build_prop:s0 exact string
            ro.unica.device u:object_r:build_prop:s0 exact string
            ro.unica.fingerprint u:object_r:build_prop:s0 exact string
            ro.unica.camera u:object_r:build_prop:s0 exact string

            #line 1 "system/sepolicy/private/property_contexts"
            """.trimIndent(),
        ),
        expectedSha256 = "",
    )
    apkJarPatch("framework-package-partitions-fingerprint", Partition.SYSTEM, "system/framework/framework.jar") {
        method("Landroid/content/pm/PackagePartitions;", "getFingerprint()Ljava/lang/String;") {
            replace("add-int/lit8 v0, v0, 0x1", "add-int/lit8 v0, v0, 0x2")
            replace(
                """
                const-string/jumbo v2, "ro.build.fingerprint"

                aput-object v2, v0, v1
                """.trimIndent(),
                """
                const-string/jumbo v3, "ro.build.fingerprint"

                aput-object v3, v0, v1

                invoke-virtual {v2}, Ljava/util/ArrayList;->size()I

                move-result v1

                add-int/lit8 v1, v1, 0x1

                const-string/jumbo v2, "ro.unica.fingerprint"

                aput-object v2, v0, v1
                """.trimIndent(),
            )
        }
    }
}

private fun signaturePatch() = samsungGeneralMod(
    id = "patch-signature",
    title = "Custom platform signature compatibility",
    description = "Allows packages signed with the AOSP test platform key (UN1CA aosp_platform.x509.pem) to share platform privileges and preserve signatures.",
) {
    apkJarPatch("services-custom-platform-signature", Partition.SYSTEM, "system/framework/services.jar") {
        change("smali_classes2/com/android/server/pm/InstallPackageHelper.smali") {
            insertAfter(
                ".field public final mContext:Landroid/content/Context;",
                "\n.field public final mCustomPlatformSignatures:[Landroid/content/pm/Signature;",
            )
            insertBefore(
                ".method public static isAdminApplication(Lcom/android/server/pm/pkg/AndroidPackage;)Z",
                """
                .method public static createSignatures([Ljava/lang/String;)[Landroid/content/pm/Signature;
                    .locals 5

                    array-length v0, p0

                    new-array v1, v0, [Landroid/content/pm/Signature;

                    const/4 v2, 0x0

                    :goto_0
                    if-ge v2, v0, :cond_0

                    new-instance v3, Landroid/content/pm/Signature;

                    aget-object v4, p0, v2

                    invoke-direct {v3, v4}, Landroid/content/pm/Signature;-><init>(Ljava/lang/String;)V

                    aput-object v3, v1, v2

                    add-int/lit8 v2, v2, 0x1

                    goto :goto_0

                    :cond_0
                    return-object v1
                .end method
                """.trimIndent() + "\n\n",
            )
        }
        method(
            "Lcom/android/server/pm/InstallPackageHelper;",
            "scanPackageForInitLI(Lcom/android/internal/pm/parsing/pkg/ParsedPackage;IILandroid/os/UserHandle;)Landroid/util/Pair;",
        ) {
            replace(
                "invoke-static {v1, v3, v2, v15}, Lcom/android/server/pm/ScanPackageUtils;->applyPolicy(Lcom/android/internal/pm/parsing/pkg/ParsedPackage;ILcom/android/server/pm/pkg/AndroidPackage;Z)V",
                """
                iget-object v5, v14, Lcom/android/server/pm/InstallPackageHelper;->mCustomPlatformSignatures:[Landroid/content/pm/Signature;

                invoke-static {v1, v3, v2, v15, v5}, Lcom/android/server/pm/ScanPackageUtils;->applyPolicy(Lcom/android/internal/pm/parsing/pkg/ParsedPackage;ILcom/android/server/pm/pkg/AndroidPackage;Z[Landroid/content/pm/Signature;)V
                """.trimIndent(),
            )
            replace(
                """
                invoke-direct {v4, v7}, Landroid/content/pm/SigningDetails;-><init>(Landroid/content/pm/SigningDetails;)V

                invoke-interface {v1, v4}, Lcom/android/internal/pm/parsing/pkg/ParsedPackage;->setSigningDetails(Landroid/content/pm/SigningDetails;)Lcom/android/internal/pm/parsing/pkg/ParsedPackage;
                """.trimIndent(),
                """
                invoke-direct {v4, v7}, Landroid/content/pm/SigningDetails;-><init>(Landroid/content/pm/SigningDetails;)V

                invoke-interface {v1, v4}, Lcom/android/internal/pm/parsing/pkg/ParsedPackage;->setSigningDetails(Landroid/content/pm/SigningDetails;)Lcom/android/internal/pm/parsing/pkg/ParsedPackage;

                iget-object v4, v14, Lcom/android/server/pm/InstallPackageHelper;->mPm:Lcom/android/server/pm/PackageManagerService;

                iget-object v4, v4, Lcom/android/server/pm/PackageManagerService;->mPlatformPackage:Lcom/android/server/pm/pkg/AndroidPackage;

                iget-object v5, v14, Lcom/android/server/pm/InstallPackageHelper;->mCustomPlatformSignatures:[Landroid/content/pm/Signature;

                iget-object v7, v2, Lcom/android/server/pm/PackageSetting;->signatures:Lcom/android/server/pm/PackageSignatures;

                iget-object v7, v7, Lcom/android/server/pm/PackageSignatures;->mSigningDetails:Landroid/content/pm/SigningDetails;

                invoke-virtual {v7}, Landroid/content/pm/SigningDetails;->getSignatures()[Landroid/content/pm/Signature;

                move-result-object v7

                invoke-static {v1, v4, v5, v7}, Lcom/android/server/pm/ScanPackageUtils;->setCustomSignatures(Lcom/android/internal/pm/parsing/pkg/ParsedPackage;Lcom/android/server/pm/pkg/AndroidPackage;[Landroid/content/pm/Signature;[Landroid/content/pm/Signature;)V
                """.trimIndent(),
            )
            replace(
                """
                check-cast v4, Landroid/content/pm/SigningDetails;

                invoke-interface {v1, v4}, Lcom/android/internal/pm/parsing/pkg/ParsedPackage;->setSigningDetails(Landroid/content/pm/SigningDetails;)Lcom/android/internal/pm/parsing/pkg/ParsedPackage;
                """.trimIndent(),
                """
                check-cast v4, Landroid/content/pm/SigningDetails;

                invoke-interface {v1, v4}, Lcom/android/internal/pm/parsing/pkg/ParsedPackage;->setSigningDetails(Landroid/content/pm/SigningDetails;)Lcom/android/internal/pm/parsing/pkg/ParsedPackage;

                iget-object v5, v14, Lcom/android/server/pm/InstallPackageHelper;->mPm:Lcom/android/server/pm/PackageManagerService;

                iget-object v5, v5, Lcom/android/server/pm/PackageManagerService;->mPlatformPackage:Lcom/android/server/pm/pkg/AndroidPackage;

                iget-object v10, v14, Lcom/android/server/pm/InstallPackageHelper;->mCustomPlatformSignatures:[Landroid/content/pm/Signature;

                invoke-virtual {v4}, Landroid/content/pm/SigningDetails;->getSignatures()[Landroid/content/pm/Signature;

                move-result-object v4

                invoke-static {v1, v5, v10, v4}, Lcom/android/server/pm/ScanPackageUtils;->setCustomSignatures(Lcom/android/internal/pm/parsing/pkg/ParsedPackage;Lcom/android/server/pm/pkg/AndroidPackage;[Landroid/content/pm/Signature;[Landroid/content/pm/Signature;)V
                """.trimIndent(),
            )
        }
        method(
            "Lcom/android/server/pm/InstallPackageHelper;",
            "scanPackageNew(Lcom/android/internal/pm/parsing/pkg/ParsedPackage;IIJLandroid/os/UserHandle;Ljava/lang/String;)Lcom/android/server/pm/ScanResult;",
        ) {
            replace(
                "invoke-static {v1, v10, v2, v5}, Lcom/android/server/pm/ScanPackageUtils;->applyPolicy(Lcom/android/internal/pm/parsing/pkg/ParsedPackage;ILcom/android/server/pm/pkg/AndroidPackage;Z)V",
                """
                iget-object v3, v14, Lcom/android/server/pm/InstallPackageHelper;->mCustomPlatformSignatures:[Landroid/content/pm/Signature;

                invoke-static {v1, v10, v2, v5, v3}, Lcom/android/server/pm/ScanPackageUtils;->applyPolicy(Lcom/android/internal/pm/parsing/pkg/ParsedPackage;ILcom/android/server/pm/pkg/AndroidPackage;Z[Landroid/content/pm/Signature;)V
                """.trimIndent(),
            )
        }
        method(
            "Lcom/android/server/pm/InstallPackageHelper;",
            "<init>(Lcom/android/server/pm/PackageManagerService;Lcom/android/server/pm/AppDataHelper;Lcom/android/server/pm/RemovePackageHelper;Lcom/android/server/pm/DeletePackageHelper;Lcom/android/server/pm/BroadcastHelper;)V",
        ) {
            insertAfter(
                "iput-object p1, p0, Lcom/android/server/pm/InstallPackageHelper;->mUpdateOwnershipHelper:Lcom/android/server/pm/UpdateOwnershipHelper;",
                """
                const-string p1, "$AOSP_PLATFORM_SIGNATURE_HEX"

                filled-new-array {p1}, [Ljava/lang/String;

                move-result-object p1

                invoke-static {p1}, Lcom/android/server/pm/InstallPackageHelper;->createSignatures([Ljava/lang/String;)[Landroid/content/pm/Signature;

                move-result-object p1

                iput-object p1, p0, Lcom/android/server/pm/InstallPackageHelper;->mCustomPlatformSignatures:[Landroid/content/pm/Signature;
                """.trimIndent(),
            )
        }
        change("smali_classes2/com/android/server/pm/PackageManagerServiceUtils.smali") {
            insertBefore(
                ".method public static copyFile(Ljava/lang/String;Ljava/io/File;Ljava/lang/String;)V",
                """
                .method public static compareSignaturesActual([Landroid/content/pm/Signature;[Landroid/content/pm/Signature;)I
                    .locals 0

                    invoke-static {p0, p1}, Lcom/android/server/pm/PackageManagerServiceUtils;->compareSignatureArrays([Landroid/content/pm/Signature;[Landroid/content/pm/Signature;)I

                    move-result p0

                    return p0
                .end method
                """.trimIndent() + "\n\n",
            )
        }
        change("smali_classes2/com/android/server/pm/ScanPackageUtils.smali") {
            insertBefore(
                ".method public static setInstantAppForUser(Lcom/android/server/pm/PackageManagerServiceInjector;Lcom/android/server/pm/PackageSetting;IZZ)V",
                """
                .method public static setCustomSignatures(Lcom/android/internal/pm/parsing/pkg/ParsedPackage;Lcom/android/server/pm/pkg/AndroidPackage;[Landroid/content/pm/Signature;[Landroid/content/pm/Signature;)V
                    .locals 0

                    invoke-static {p2, p3}, Lcom/android/server/pm/ScanPackageUtils;->signedWithCustomSignatures([Landroid/content/pm/Signature;[Landroid/content/pm/Signature;)Z

                    move-result p2

                    if-eqz p2, :cond_1

                    if-nez p1, :cond_0

                    goto :goto_0

                    :cond_0
                    invoke-interface {p1}, Lcom/android/server/pm/pkg/AndroidPackage;->getSigningDetails()Landroid/content/pm/SigningDetails;

                    move-result-object p1

                    invoke-interface {p0, p1}, Lcom/android/internal/pm/parsing/pkg/ParsedPackage;->setSigningDetails(Landroid/content/pm/SigningDetails;)Lcom/android/internal/pm/parsing/pkg/ParsedPackage;

                    :cond_1
                    :goto_0
                    return-void
                .end method

                .method public static signedWithCustomSignatures([Landroid/content/pm/Signature;[Landroid/content/pm/Signature;)Z
                    .locals 0

                    invoke-static {p0, p1}, Lcom/android/server/pm/PackageManagerServiceUtils;->compareSignaturesActual([Landroid/content/pm/Signature;[Landroid/content/pm/Signature;)I

                    move-result p0

                    if-nez p0, :cond_0

                    const/4 p0, 0x1

                    goto :goto_0

                    :cond_0
                    const/4 p0, 0x0

                    :goto_0
                    return p0
                .end method
                """.trimIndent() + "\n\n",
            )
        }
        method(
            "Lcom/android/server/pm/ScanPackageUtils;",
            "applyPolicy(Lcom/android/internal/pm/parsing/pkg/ParsedPackage;ILcom/android/server/pm/pkg/AndroidPackage;Z)V",
        ) {
            replace(
                """
                if-nez p1, :cond_b

                if-eqz p2, :cond_c

                invoke-interface {p2}, Lcom/android/server/pm/pkg/AndroidPackage;->getSigningDetails()Landroid/content/pm/SigningDetails;

                move-result-object p1

                invoke-interface {p0}, Lcom/android/internal/pm/parsing/pkg/ParsedPackage;->getSigningDetails()Landroid/content/pm/SigningDetails;

                move-result-object p2

                invoke-static {p1, p2}, Lcom/android/server/pm/PackageManagerServiceUtils;->compareSignatures(Landroid/content/pm/SigningDetails;Landroid/content/pm/SigningDetails;)I

                move-result p1

                if-nez p1, :cond_c

                :cond_b
                move v1, v2

                :cond_c
                """.trimIndent(),
                """
                if-nez p1, :cond_lti_sig_true

                if-eqz p2, :cond_c

                invoke-interface {p2}, Lcom/android/server/pm/pkg/AndroidPackage;->getSigningDetails()Landroid/content/pm/SigningDetails;

                move-result-object p1

                invoke-interface {p0}, Lcom/android/internal/pm/parsing/pkg/ParsedPackage;->getSigningDetails()Landroid/content/pm/SigningDetails;

                move-result-object p2

                invoke-static {p1, p2}, Lcom/android/server/pm/PackageManagerServiceUtils;->compareSignatures(Landroid/content/pm/SigningDetails;Landroid/content/pm/SigningDetails;)I

                move-result p1

                if-eqz p1, :cond_lti_sig_true

                :cond_c
                invoke-interface {p0}, Lcom/android/internal/pm/parsing/pkg/ParsedPackage;->getSigningDetails()Landroid/content/pm/SigningDetails;

                move-result-object p1

                invoke-virtual {p1}, Landroid/content/pm/SigningDetails;->getSignatures()[Landroid/content/pm/Signature;

                move-result-object p1

                invoke-static {p4, p1}, Lcom/android/server/pm/ScanPackageUtils;->signedWithCustomSignatures([Landroid/content/pm/Signature;[Landroid/content/pm/Signature;)Z

                move-result p1

                if-eqz p1, :cond_lti_sig_done

                :cond_lti_sig_true
                move v1, v2

                :cond_lti_sig_done
                """.trimIndent(),
            )
        }
        change("smali_classes2/com/android/server/pm/ScanPackageUtils.smali") {
            replace(
                ".method public static applyPolicy(Lcom/android/internal/pm/parsing/pkg/ParsedPackage;ILcom/android/server/pm/pkg/AndroidPackage;Z)V",
                ".method public static applyPolicy(Lcom/android/internal/pm/parsing/pkg/ParsedPackage;ILcom/android/server/pm/pkg/AndroidPackage;Z[Landroid/content/pm/Signature;)V",
            )
        }
    }
}

private fun miscsExtraPatch() = samsungGeneralMod(
    id = "patch-miscs",
    title = "Disable OEM unlock prop, RescueParty & vendor mismatch dialog",
    description = "Sets ro.oem_unlock_supported=0, disables RescueParty, uses ro.product.vendor.model in FreecessController, and suppresses vendor fingerprint mismatch dialogs.",
) {
    propertyPatch("vendor-oem-unlock-0", Partition.VENDOR, "build.prop", "ro.oem_unlock_supported", literal("0"))
    apkJarPatch("services-miscs-patches", Partition.SYSTEM, "system/framework/services.jar") {
        method("Lcom/android/server/RescueParty;", "-${'$'}${'$'}Nest${'$'}smisDisabled()Z") {
            insertAfter(
                ".locals 6",
                """
                const/4 v0, 0x1

                return v0
                """.trimIndent(),
            )
        }
        method("Lcom/android/server/am/FreecessController;", "<clinit>()V") {
            replace(
                "const-string/jumbo v2, \"ro.product.model\"",
                "const-string/jumbo v2, \"ro.product.vendor.model\"",
            )
        }
        method("Lcom/android/server/am/ActivityManagerService${'$'}${'$'}ExternalSyntheticLambda6;", "run()V") {
            replace(
                """
                const-string v4, "Build fingerprint is not consistent, warning user"

                invoke-static {v2, v4}, Landroid/util/Slog;->e(Ljava/lang/String;Ljava/lang/String;)I

                iget-object v2, p0, Lcom/android/server/wm/ActivityTaskManagerService${'$'}LocalService;->this${'$'}0:Lcom/android/server/wm/ActivityTaskManagerService;

                iget-object v2, v2, Lcom/android/server/wm/ActivityTaskManagerService;->mUiHandler:Lcom/android/server/wm/ActivityTaskManagerService${'$'}UiHandler;

                new-instance v4, Lcom/android/server/wm/ActivityTaskManagerService${'$'}LocalService${'$'}${'$'}ExternalSyntheticLambda4;

                const/4 v5, 0x2

                invoke-direct {v4, p0, v5}, Lcom/android/server/wm/ActivityTaskManagerService${'$'}LocalService${'$'}${'$'}ExternalSyntheticLambda4;-><init>(Lcom/android/server/wm/ActivityTaskManagerService${'$'}LocalService;I)V

                invoke-virtual {v2, v4}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z
                """.trimIndent(),
                """
                const-string v4, "Build fingerprint is not consistent"

                invoke-static {v2, v4}, Landroid/util/Slog;->e(Ljava/lang/String;Ljava/lang/String;)I
                """.trimIndent(),
            )
        }
        method("Lcom/android/server/wm/ActivityTaskManagerService${'$'}LocalService${'$'}${'$'}ExternalSyntheticLambda4;", "run()V") {
            insertAfter(
                "packed-switch v0, :pswitch_data_0",
                "return-void",
            )
        }
    }
}

private fun adbDebugPatch() = samsungGeneralMod(
    id = "patch-adb-debug",
    title = "Enable early ADB debugging & kernel logging",
    description = "Disables ADB RSA auth, enables klogd and full Samsung logging, and triggers sys.usb.config=adb in init.usb.rc.",
) {
    propertyPatch("adb-secure-system", Partition.SYSTEM, "system/build.prop", "ro.adb.secure", literal("0"))
    propertyPatch("adb-secure-vendor", Partition.VENDOR, "build.prop", "ro.adb.secure", literal("0"))
    propertyPatch("adb-logd-kernel", Partition.SYSTEM, "system/build.prop", "ro.logd.kernel", literal("true"))
    propertyPatch("adb-semlevel", Partition.SYSTEM, "system/build.prop", "persist.log.semlevel", literal("0xFFFFFFFF"))
    textPatch(
        id = "init-usb-adb-trigger",
        partition = Partition.SYSTEM,
        path = "system/etc/init/hw/init.usb.rc",
        context = "# USB configuration common for all android devices",
        replacement = literal(
            """
            # USB configuration common for all android devices
            on property:persist.vendor.radio.port_index=""
                setprop sys.usb.config adb
            """.trimIndent(),
        ),
        expectedSha256 = "",
    )
}

private fun cameraMetadataModelPatch() = samsungGeneralMod(
    id = "patch-camera-model",
    title = "Fix photo/video EXIF model metadata (libstagefright)",
    description = "Redirects ro.product.model lookups in 32-bit and 64-bit libstagefright.so to ro.boot.em.model.",
) {
    binaryPatch(
        id = "stagefright-32-model",
        partition = Partition.SYSTEM,
        path = "system/lib/libstagefright.so",
        findHex = "726f2e70726f647563742e6d6f64656c00",
        replaceHex = "726f2e626f6f742e656d2e6d6f64656c00",
    )
    binaryPatch(
        id = "stagefright-64-model",
        partition = Partition.SYSTEM,
        path = "system/lib64/libstagefright.so",
        findHex = "726f2e70726f647563742e6d6f64656c00",
        replaceHex = "726f2e626f6f742e656d2e6d6f64656c00",
    )
}

private fun vulkanRcPatch() = samsungGeneralMod(
    id = "patch-vulkan-rc",
    title = "UN1CA Vulkan UI renderer toggle init script",
    description = "Installs UN1CA /system/etc/init/vulkan.rc to apply debug.hwui.renderer from persist.sys.unica.vulkan on boot.",
    assets = mapOf("assets/vulkan.rc" to "assets/samsung/etc/init/vulkan.rc"),
) {
    copy("copy-vulkan-rc", "assets/vulkan.rc", Partition.SYSTEM, "system/etc/init/vulkan.rc", metadata = PATCH_FILE_METADATA)
}

private fun debloatPatch() = samsungGeneralMod(
    id = "patch-debloat",
    title = "UN1CA boot-image & framework ISA debloat",
    description = "Removes donor boot-image.bprof/prof and system/framework/{arm,arm64} prebuilt oat directories.",
) {
    delete("delete-boot-bprof", Partition.SYSTEM, "system/etc/boot-image.bprof")
    delete("delete-boot-prof", Partition.SYSTEM, "system/etc/boot-image.prof")
    delete("delete-fw-arm", Partition.SYSTEM, "system/framework/arm")
    delete("delete-fw-arm64", Partition.SYSTEM, "system/framework/arm64")
}
