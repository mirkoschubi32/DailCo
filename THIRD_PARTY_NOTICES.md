# Third-party components and licences / Drittanbieterkomponenten und Lizenzen

[README](README.md) · [Deutsch](README.de.md) · [Project licence](LICENSE) · [Building](BUILDING.md)

Status: preliminary inventory of the declared DailCo 0.9.2 dependencies, reviewed 2026-12-29. This is **not** an exhaustive bill of materials, a completed licence clearance, or an F-Droid approval. It records upstream licence information for the declared direct coordinates; the exact resolved runtime and build dependencies, binary contents, source availability and required notices still need review before public distribution.

DailCo's original project code, project-authored resources and documentation are GPL-3.0-only. This does not change the licences applicable to third-party materials, the Gradle wrapper, or external data. Retain the applicable licence texts, copyright and attribution notices and make corresponding source available as required by the actual component licence and the distribution method.

## Runtime dependencies declared in app/build.gradle.kts

| Declared dependency | Version | Upstream licence information | Evidence |
| --- | --- | --- | --- |
| androidx.activity:activity-compose | 1.10.1 | Apache-2.0 (AndroidX project) | [AndroidX licence](https://github.com/androidx/androidx/blob/androidx-main/LICENSE.txt) |
| androidx.compose.ui:ui | 1.8.2 | Apache-2.0 (AndroidX project) | [AndroidX](https://github.com/androidx/androidx) |
| androidx.compose.ui:ui-tooling-preview | 1.8.2 | Apache-2.0 (AndroidX project) | [AndroidX](https://github.com/androidx/androidx) |
| androidx.compose.foundation:foundation | 1.8.2 | Apache-2.0 (AndroidX project) | [AndroidX](https://github.com/androidx/androidx) |
| androidx.compose.material3:material3 | 1.3.2 | Apache-2.0 (AndroidX project) | [AndroidX](https://github.com/androidx/androidx) |
| org.jetbrains.kotlinx:kotlinx-coroutines-android | 1.10.2 | Apache-2.0 | [kotlinx.coroutines licence](https://github.com/Kotlin/kotlinx.coroutines/blob/master/LICENSE.txt) |
| com.sun.mail:android-mail | 1.6.8 | EPL-2.0 with GPL-2.0 + Classpath exception as secondary licence; parent metadata also references EDL-1.0 | [Versioned Maven POM](https://central.sonatype.com/artifact/com.sun.mail/android-mail/1.6.8), [parent](https://central.sonatype.com/artifact/com.sun.mail/android/1.6.8) |
| com.sun.mail:android-activation | 1.6.8 | POM header: EDL-1.0 (BSD-3-Clause); parent licence metadata also includes EPL-2.0 and GPL-2.0 + Classpath exception. Check each bundled component's actual notices. | [Versioned Maven POM](https://central.sonatype.com/artifact/com.sun.mail/android-activation/1.6.8), [parent](https://central.sonatype.com/artifact/com.sun.mail/android/1.6.8) |

Apache-2.0 code can be combined with GPLv3 code with applicable notices preserved. See [GNU GPLv3 quick guide](https://www.gnu.org/licenses/quick-guide-gplv3.html). The GNU Classpath exception is important for linking independent modules to a GPLv2 library; it does not simply change GPLv2 into GPLv3. Jakarta Mail and its Android activation fork keep upstream terms. Review actual files and their applicable exception or permissive licence, rather than relying solely on inherited Maven metadata. See [Eclipse licence explanation](https://blogs.eclipse.org/post/wayne-beaton/eclipse-project-licenses) and the [Classpath exception](https://www.gnu.org/software/classpath/license.html).

## Build, debug and tests (not automatically release-runtime dependencies)

| Declared component | Version | Upstream licence information / scope |
| --- | --- | --- |
| Gradle wrapper and Gradle | 8.13 | Apache-2.0; the actual checked-in wrapper JAR contains META-INF/LICENSE. [Gradle licence](https://github.com/gradle/gradle/blob/master/LICENSE) |
| Android Gradle Plugin | 8.13.2 | Android tools; verify exact plugin and its resolved transitive tools separately. [AOSP tools source](https://android.googlesource.com/platform/tools/base/) |
| Kotlin Android and Compose compiler plugins, implied Kotlin standard library | 2.2.21 declared plugin | Kotlin project is Apache-2.0; verify actual resolved stdlib and compiler components. [Kotlin project](https://github.com/JetBrains/kotlin) |
| androidx.compose.ui:ui-tooling | 1.8.2 | Apache-2.0 (AndroidX); debugImplementation, not declared for release |
| junit:junit | 4.13.2 | EPL-1.0; testImplementation, not part of the production APK. [Exact Maven POM](https://central.sonatype.com/artifact/junit/junit/4.13.2) |
| org.json:json | 20240303 | Public-domain upstream declaration; testImplementation. [Exact Maven POM](https://central.sonatype.com/artifact/org.json/json/20240303), [upstream licence](https://github.com/stleary/JSON-java/blob/master/LICENSE) |

Android runtime framework APIs, including Android's own org.json implementation, are not the same as the separate JVM test dependency. Android SDK/build-tool distribution and terms are a separate topic. EPL-1.0 is not in general compatible with combined GPL program distribution; the JUnit dependency is only used for local tests, and no combined test binaries should be released without a separate check. See [Eclipse EPL-1.0 FAQ](https://www.eclipse.org/legal/epl/faq/).

## Required release audit / Noch offene Prüfungen

The direct review identified no obvious blocker for choosing GPL-3.0-only for the project's own code, provided the actual third-party components are used and distributed in accordance with their own terms. This is a preliminary technical and licensing review, not a legal opinion.

Before public GitHub APK distribution or F-Droid submission:

1. Generate the resolved Gradle dependency reports locally. Direct declarations do not establish which exact transitive dependencies or variants are selected. Run from the project root (files go outside the Git working tree):
   ```bash
   ./gradlew :app:dependencies --configuration releaseRuntimeClasspath --console=plain > "$HOME/DailCo_Abhaengigkeiten_Release.txt"
   ./gradlew :app:dependencies --configuration debugUnitTestRuntimeClasspath --console=plain > "$HOME/DailCo_Abhaengigkeiten_Tests.txt"
   ./gradlew :app:buildEnvironment --console=plain > "$HOME/DailCo_Build_Umgebung.txt"
   ```
   Inspect versions, resolution errors, all transitive libraries and FOSS eligibility; do not treat a successful dependency-report command as a completed licence audit.
2. Check the actual downloaded AARs/JARs and the assembled release APK, preserve all upstream licence texts, copyright/attribution notices and exception texts, and document their distribution obligations. The present Gradle packaging merges a set of common META-INF/LICENSE and NOTICE names; this alone is not proof that every required notice survives packaging. Supply applicable third-party notices and corresponding source as required by the actual release.
3. Review Android build tooling, prebuilt wrapper provenance, source availability, reproducibility and signing. Ensure the source tag corresponds to the binary. The original DailCo GPL text is included offline in About; the preliminary inventory is not a substitute for complete third-party notices.
4. Review the external data providers separately: Open-Meteo, Kraken, chosen RSS/Atom feeds, iCalendar and IMAP. Their data licences, terms, attribution and access rules are not made GPL by the app licence. See [PRIVACY.md](PRIVACY.md).
5. Verify the rights to release all original code and assets under GPL, including AI-assisted contributions. Do not publish private data, keys, private feed or calendar URLs, or signing secrets.
6. Re-run all unit tests and test the actual device build. Keep the Git repository private until the owner decides to publish after the outstanding review.

Relevant F-Droid documentation: [Inclusion Policy](https://f-droid.org/docs/Inclusion_Policy/) and [submission checklist](https://f-droid.org/en/docs/Submitting_to_F-Droid_Quick_Start_Guide/).

## Kurzfassung (Deutsch)

Die eigene Software ist GPL-3.0-only. Die eingebundenen Komponenten behalten ihre eigenen Open-Source-Lizenzen. Bei den E-Mail-Bibliotheken sind Lizenzkombinationen und Ausnahmen zu beachten. JUnit und JSON-java werden hier nur in JVM-Unit-Tests verwendet. Die oben stehende Liste basiert auf den direkt deklarierten Abhängigkeiten, nicht auf einem vollständigen aus Gradle ermittelten Abhängigkeitsbaum. Vollständige Drittanbieterhinweise, die Quellcode-Bereitstellung, externe Dienste und die F-Droid-Eignung werden erst nach Prüfung des realen Builds abschließend bewertet.
