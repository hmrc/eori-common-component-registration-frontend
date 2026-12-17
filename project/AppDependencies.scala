import sbt.*

object AppDependencies {
  import play.core.PlayVersion

  val mongoDbVersion   = "2.15.0"
  val bootstrapVersion = "10.10.0"
  val playVersion      = 30

  val compileDependencies: Seq[ModuleID] = Seq(
    "uk.gov.hmrc"       %% s"bootstrap-frontend-play-$playVersion"            % bootstrapVersion,
    "uk.gov.hmrc"       %% s"play-conditional-form-mapping-play-$playVersion" % "3.5.0",
    "uk.gov.hmrc"       %% s"domain-play-$playVersion"                        % "13.0.0",
    "uk.gov.hmrc.mongo" %% s"hmrc-mongo-play-$playVersion"                    % mongoDbVersion,
    "uk.gov.hmrc"       %% s"play-frontend-hmrc-play-$playVersion"            % "13.19.0",
    "uk.gov.hmrc"       %% s"internal-auth-client-play-$playVersion"          % "4.4.0",
  )

  val overrides: Seq[ModuleID] = Seq(
    "ch.qos.logback"     % "logback-core"                                     % "1.6.8",
    "at.yawk.lz4"        %  "lz4-java"                                        % "1.16.0",
    "org.apache.commons" % "commons-lang3"                                    % "3.22.0",
  )

  val testDependencies: Seq[ModuleID] = Seq(
    "uk.gov.hmrc"            %% s"bootstrap-test-play-$playVersion"  % bootstrapVersion    % "test",
    "org.scalatest"          %% "scalatest"                          % "3.2.20"            % "test,it",
    "org.playframework"      %% "play-test"                          % PlayVersion.current % "test,it",
    "org.scalatestplus.play" %% "scalatestplus-play"                 % "7.0.2"             % "test,it",
    "org.scalacheck"         %% "scalacheck"                         % "1.20.0"            % "test,it",
    "org.scalatestplus"      %% "scalacheck-1-15"                    % "3.2.11.0"          % "test,it",
    "org.jsoup"               % "jsoup"                              % "1.24.1"            % "test,it",
    "us.codecraft"            % "xsoup"                              % "0.3.7"             % "test,it",
    "org.mockito"             % "mockito-core"                       % "5.23.0"            % "test,it",
    "uk.gov.hmrc.mongo"      %% s"hmrc-mongo-test-play-$playVersion" % mongoDbVersion      % "test, it",
  )

  def apply(): Seq[ModuleID] = compileDependencies ++ testDependencies
}
