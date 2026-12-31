# Third-party components and licences / Drittanbieterkomponenten und Lizenzen

[README](README.md) · [Deutsch](README.de.md) · [Project licence](LICENSE) · [Building](BUILDING.md)

Status: resolved dependency inventory and technical licence review, 2026-12-29. The local Gradle reports contained 84 release, 93 test/debug and 150 build coordinates; all were found in the cache inventory. The previous unsigned APK and its seven extracted licence entries were checked. The exact Mail/Activation 1.6.8 source archives were reviewed. This is **not** a legal clearance, an exact binary SBOM or F-Droid approval. Rebuild and verify the updated APK and complete the remaining release checks below.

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
| com.sun.mail:android-mail | 1.6.8 | EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0; confirmed in 234 Java source headers | [Versioned Maven POM](https://central.sonatype.com/artifact/com.sun.mail/android-mail/1.6.8), [parent](https://central.sonatype.com/artifact/com.sun.mail/android/1.6.8) |
| com.sun.mail:android-activation | 1.6.8 | EDL-1.0 (BSD-3-Clause); confirmed in 24 Java source headers. Shared archive-level Jakarta Mail licence/notice also preserved. | [Versioned Maven POM](https://central.sonatype.com/artifact/com.sun.mail/android-activation/1.6.8), [parent](https://central.sonatype.com/artifact/com.sun.mail/android/1.6.8) |

Apache-2.0 code can be combined with GPLv3 code with applicable notices preserved. See [GNU GPLv3 quick guide](https://www.gnu.org/licenses/quick-guide-gplv3.html). The GNU Classpath exception is important for linking independent modules to a GPLv2 library; it does not simply change GPLv2 into GPLv3. Jakarta Mail and its Android activation fork keep upstream terms. The exact 1.6.8 Java source headers were checked; the two libraries retain their separate upstream terms. See [Eclipse licence explanation](https://blogs.eclipse.org/post/wayne-beaton/eclipse-project-licenses) and the [Classpath exception](https://www.gnu.org/software/classpath/license.html).

## Resolved release inventory and offline notices

The full 84-coordinate release inventory is available in [Third-Party-Index.txt](app/src/main/assets/licenses/Third-Party-Index.txt). The list includes metadata, BOMs and variants, not 84 separately embedded binary archives. The principal licences are Apache-2.0 (AndroidX, Kotlin, kotlinx.coroutines, JetBrains Annotations, Guava ListenableFuture and JSpecify), and the distinct Mail/Activation licences described above.

The following files are supplied with the project and will also be packaged as app assets; the plain-text versions are readable under Settings → About → Third-party licences (offline):

- [Apache-2.0.txt](app/src/main/assets/licenses/Apache-2.0.txt)
- [Jakarta-Mail-LICENSE.md](app/src/main/assets/licenses/Jakarta-Mail-LICENSE.md)
- [Jakarta-Mail-NOTICE.md](app/src/main/assets/licenses/Jakarta-Mail-NOTICE.md)
- [Eclipse-Specification-License.html](app/src/main/assets/licenses/Eclipse-Specification-License.html)
- [Android-Activation-EDL-1.0.txt](app/src/main/assets/licenses/Android-Activation-EDL-1.0.txt)
- [Mail-Activation-Copyright.txt](app/src/main/assets/licenses/Mail-Activation-Copyright.txt)
- [Eclipse-Specification-License.txt](app/src/main/assets/licenses/Eclipse-Specification-License.txt)
- [Third-Party-Index.txt](app/src/main/assets/licenses/Third-Party-Index.txt)


The Apache text, Jakarta Mail LICENSE/NOTICE and original Eclipse specification licence are unchanged upstream bytes from the supplied archives. Android-Activation-EDL-1.0.txt combines the original copyright notices from the 1.6.8 source headers with the EDL/BSD-3-Clause conditions preserved in the inspected upstream Jakarta Activation licensing text. This addresses the missing EDL text; the source archives also contain the shared Jakarta Mail LICENSE/NOTICE, which are retained. The copyright file includes original distinct copyright lines (including Jason Mehrens where applicable).

### Exact source archives and distribution

The inspected source archives match the Gradle cache SHA-256 evidence:

- android-mail-1.6.8-sources.jar: `7763e3823802a4552889b126c1f7d3ff00a55fcb3e550b6c2e0867bc9e1dfa24`
- android-activation-1.6.8-sources.jar: `0fb02660786f154580b62d1636096c19a0d187db238e30f753635463b363f743`

The upstream project is [Jakarta Mail](https://github.com/eclipse-ee4j/mail). The versioned source artefacts are listed at [android-mail 1.6.8](https://central.sonatype.com/artifact/com.sun.mail/android-mail/1.6.8) and [android-activation 1.6.8](https://central.sonatype.com/artifact/com.sun.mail/android-activation/1.6.8). Before distributing an APK, verify and make the complete corresponding sources and necessary build scripts available under their applicable licences in a manner appropriate to the release. Preserve the exact source artefacts; a generic link to the project or a source JAR without sufficient build context is not itself proof of compliance. Do not copy test/build dependencies into the release distribution unnecessarily.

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

Release verification for GitHub APK distribution or F-Droid submission:

1. The resolved Gradle dependency reports have been generated and inspected for 0.9.2. Version 0.9.5 does not change the declared dependencies; regenerate and compare the release dependency graph before distribution. Regenerate after dependency changes: Direct declarations do not establish which exact transitive dependencies or variants are selected. Run from the project root (files go outside the Git working tree):
   ```bash
   ./gradlew :app:dependencies --configuration releaseRuntimeClasspath --console=plain > "$HOME/DailCo_Abhaengigkeiten_Release.txt"
   ./gradlew :app:dependencies --configuration debugUnitTestRuntimeClasspath --console=plain > "$HOME/DailCo_Abhaengigkeiten_Tests.txt"
   ./gradlew :app:buildEnvironment --console=plain > "$HOME/DailCo_Build_Umgebung.txt"
   ```
   Inspect versions, resolution errors, all transitive libraries and FOSS eligibility; do not treat a successful dependency-report command as a completed licence audit.
2. Rebuild and verify the updated APK contains the offline notices listed above. The previous APK and the cache-extracted documents were checked, including the Mail/Activation source headers. Individual Apache-source attribution headers have not all been independently reviewed; complete the required attribution and corresponding-source checks for release distribution.
3. Review Android build tooling, prebuilt wrapper provenance, source availability, reproducibility and signing. Ensure the source tag corresponds to the binary.
4. Review the external data providers separately: Open-Meteo, Kraken, chosen RSS/Atom feeds, iCalendar and IMAP. Their data licences, terms, attribution and access rules are not made GPL by the app licence. See [PRIVACY.md](PRIVACY.md).
5. Verify the rights to release all original code and assets under GPL, including AI-assisted contributions. Do not publish private data, keys, private feed or calendar URLs, or signing secrets.
6. Re-run all unit tests and test the actual device build.

Relevant F-Droid documentation: [Inclusion Policy](https://f-droid.org/docs/Inclusion_Policy/) and [submission checklist](https://f-droid.org/en/docs/Submitting_to_F-Droid_Quick_Start_Guide/).

## Kurzfassung (Deutsch)

Die eigene Software ist GPL-3.0-only. Die eingebundenen Komponenten behalten ihre eigenen Open-Source-Lizenzen. Bei den E-Mail-Bibliotheken sind Lizenzkombinationen und Ausnahmen zu beachten. JUnit und JSON-java werden hier nur in JVM-Unit-Tests verwendet. Das vollständige aufgelöste Release-Inventar ist oben verlinkt; die Mail-/Activation-Quellarchive wurden geprüft. Die Lizenztexte sind offline in der App vorgesehen. Der aktualisierte Build, die vollständige Quellcode-Bereitstellung, noch erforderliche individuelle Hinweise, externe Dienste und F-Droid-Eignung sind vor der Veröffentlichung zu prüfen.


### External service notes (0.9.5)

- Open-Meteo: free hosted API for non-commercial use under its [terms](https://open-meteo.com/en/terms); weather data CC BY 4.0, processed by DailCo and attributed with the licence link. The local quota is deliberately 90% of documented limits; server-side weighted calls and shared IP/application limits may differ. Open-Meteo confirmed on 31 December 2026 that the described non-commercial open-source app generally qualifies for the free API, with IP-based and combined app-wide limits, and that attribution in expanded tiles is acceptable. DailCo reduces repeat requests with forecast caching and cooldowns; displayed server headers are only the last response, not a guarantee of the app-wide allowance. GeoNames location data are attributed via Open-Meteo.
- Kraken: the Market Data Team confirmed that the described app display does not need a separate licence or fee; display attribution “Market Data: Kraken”, no logo or implied endorsement. No standalone redistribution of the raw dataset, feed, API, export or download. See [EEA terms](https://www.kraken.com/legal/eea-terms) and applicable API limits. Confidential correspondence is not included in the source tree.
- The device encryption implementation uses Android Keystore and platform cryptographic APIs; no new library dependency is introduced.
