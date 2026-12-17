import com.typesafe.sbt.packager.MappingsHelper.*
import play.sbt.routes.RoutesKeys
import play.sbt.routes.RoutesKeys.*
import uk.gov.hmrc.DefaultBuildSettings.{addTestReportOption, defaultSettings, scalaSettings, targetJvm}

import scala.language.postfixOps

Universal / mappings ++= directory(baseDirectory.value / "public")
// see https://stackoverflow.com/a/37180566

name := "eori-common-component-registration-frontend"

ThisBuild / majorVersion := 0
ThisBuild / scalaVersion := "3.9.0"

PlayKeys.devSettings := Seq("play.server.http.port" -> "6751")

lazy val IntegrationTest = config("it") extend Test

val testConfig = Seq(IntegrationTest, Test)

lazy val microservice = (project in file("."))
  .enablePlugins(play.sbt.PlayScala, SbtDistributablesPlugin)
  .disablePlugins(sbt.plugins.JUnitXmlReportPlugin)
  .configs(testConfig: _*)
  .settings(
    scalacOptions ++= Seq(
      "-deprecation",       // Warn if for usages of deprecated APIs.
      "-Xlint",             // Enable recommended additional warnings.
      "-unchecked",         // Enable additional warnings where generated code depends on assumptions.
      "-Wunused:imports",   // Warn if an import selector is not referenced.
      "-Wunused:privates",  // Warn if a private member is unused.
      "-Wunused:patvars",   // Warn if a variable bound in a pattern is unused.
      "-Wunused:locals",    // Warn if a local definition is unused.
      "-Wunused:explicits", // Warn if an explicit parameter is unused.
      "-Wunused:implicits", // Warn if an implicit parameter is unused.
      "-Wunused:nowarn",     // Warn if unnecessary @nowarn annotations are used.
      "-Wconf:msg=unused import&src=html/.*:s",
      "-Wconf:src=routes/.*:s"
    ),
    commonSettings,
    unitTestSettings,
    integrationTestSettings,
    playSettings,
    scoverageSettings,
    twirlSettings,
    TwirlKeys.templateImports += "uk.gov.hmrc.eoricommoncomponent.frontend.models._",
    excludeDependencies += ExclusionRule("org.lz4", "lz4-java"),

    // Override sbt-auto-build's default JVM target (Java 11) to match our Java 21 runtime.
    uk.gov.hmrc.DefaultBuildSettings.targetJvm := "jvm-21",
  )

def filterTestsOnPackageName(rootPackage: String): String => Boolean = {
  testName => testName startsWith rootPackage
}

lazy val unitTestSettings =
  inConfig(Test)(Defaults.testTasks) ++
    Seq(
      Test / testOptions := Seq(Tests.Filter(filterTestsOnPackageName("unit"))),
      Test / testOptions += Tests.Argument(TestFrameworks.ScalaTest, "-oD"),
      Test / fork := true,
      Test / unmanagedSourceDirectories := Seq((Test / baseDirectory).value / "test"),
      addTestReportOption(Test, "test-reports")
    )

lazy val integrationTestSettings =
  inConfig(IntegrationTest)(Defaults.testTasks) ++
    Seq(
      IntegrationTest / testOptions := Seq(Tests.Filters(Seq(filterTestsOnPackageName("integration")))),
      IntegrationTest / testOptions += Tests.Argument(TestFrameworks.ScalaTest, "-oD"),
      IntegrationTest / fork := false,
      IntegrationTest / parallelExecution := false,
      addTestReportOption(IntegrationTest, "int-test-reports")
    )

lazy val commonSettings: Seq[Setting[_]] = defaultSettings()

lazy val playSettings: Seq[Setting[_]] = Seq(
  routesImport ++= Seq("uk.gov.hmrc.eoricommoncomponent.frontend.domain._"),
  RoutesKeys.routesImport += "uk.gov.hmrc.eoricommoncomponent.frontend.models._"
)

lazy val twirlSettings: Seq[Setting[_]] = Seq(
  TwirlKeys.templateImports ++= Seq(
    "uk.gov.hmrc.eoricommoncomponent.frontend.views.html._",
    "uk.gov.hmrc.eoricommoncomponent.frontend.domain._"
  )
)

lazy val scoverageSettings = {
  import scoverage.ScoverageKeys

  Seq(
    // Semicolon-separated list of regexs matching classes to exclude
    ScoverageKeys.coverageExcludedPackages := List(
      "<empty>",
      "Reverse.*",
      "uk.gov.hmrc.eoricommoncomponent.frontend.views.*",
      "uk.gov.hmrc.eoricommoncomponent.frontend.controllers.nonProd.*",
      "uk.gov.hmrc.eoricommoncomponent.frontend.controllers.testOnly.*",
      "uk.gov.hmrc.eoricommoncomponent.models.*",
      "uk.gov.hmrc.eoricommoncomponent.config.*",
      "logger.*\\(.*\\)",
      ".*(AuthService|BuildInfo|Routes|TestOnly).*"
    ).mkString(";"),
    ScoverageKeys.coverageMinimumStmtTotal := 90,
    ScoverageKeys.coverageMinimumBranchTotal := 85,
    ScoverageKeys.coverageFailOnMinimum := true,
    ScoverageKeys.coverageHighlighting := true,
    Test / parallelExecution := false
  )
}

libraryDependencies ++= AppDependencies()

dependencyOverrides ++= AppDependencies.overrides

TwirlKeys.templateImports ++= Seq(
  "uk.gov.hmrc.govukfrontend.views.html.components._",
  "uk.gov.hmrc.hmrcfrontend.views.html.components._",
  "uk.gov.hmrc.hmrcfrontend.views.html.helpers._"
)
