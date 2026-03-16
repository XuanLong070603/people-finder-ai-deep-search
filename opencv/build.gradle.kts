@file:Suppress("UnstableApiUsage")

plugins {
    id("fxc.android.library")
}

android {
    namespace = "org.opencv"

    defaultConfig {
        // Giữ minSdk 21 nếu OpenCV yêu cầu thấp hơn mức chung của Project (25)
        minSdk = 21

        externalNativeBuild {
            cmake {
                arguments("-DANDROID_STL=c++_shared")
                targets("opencv_jni_shared")
            }
        }
    }

    buildTypes {
        debug {
            // Cấu hình riêng cho debug nếu cần
        }
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android.txt"), "proguard-rules.txt")
        }
    }

    packaging {
        jniLibs {
            keepDebugSymbols.add("**/*.so")
        }
    }

    sourceSets {
        getByName("main") {
            jniLibs.srcDirs("native/libs")
            java.srcDirs("java/src")
            res.srcDirs("java/res")
            manifest.srcFile("java/AndroidManifest.xml")
        }
    }

    externalNativeBuild {
        cmake {
            path = file("${projectDir}/libcxx_helper/CMakeLists.txt")
        }
    }

    buildFeatures {
        prefabPublishing = true
        // buildConfig = true đã được set trong gradle.properties toàn cục
    }

    prefab {
        create("opencv_jni_shared") {
            headers = "native/jni/include"
        }
    }
}
