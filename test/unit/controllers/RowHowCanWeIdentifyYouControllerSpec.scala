/*
 * Copyright 2026 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package unit.controllers

import org.mockito.ArgumentMatchers.{any, eq => eqTo}
import org.mockito.Mockito.{never, reset, verify, when}
import org.scalatest.BeforeAndAfterEach
import play.api.mvc.{AnyContent, Request}
import play.api.test.Helpers._
import uk.gov.hmrc.auth.core.AuthConnector
import uk.gov.hmrc.eoricommoncomponent.frontend.controllers.RowHowCanWeIdentifyYouController
import uk.gov.hmrc.eoricommoncomponent.frontend.domain.{CdsOrganisationType, RowHowCanWeIdentifyYouChoice}
import uk.gov.hmrc.eoricommoncomponent.frontend.domain.registration.UserLocation
import uk.gov.hmrc.eoricommoncomponent.frontend.forms.RowHowCanWeIdentifyYouFormProvider
import uk.gov.hmrc.eoricommoncomponent.frontend.services.SubscriptionDetailsService
import uk.gov.hmrc.eoricommoncomponent.frontend.services.cache.RequestSessionData
import uk.gov.hmrc.eoricommoncomponent.frontend.views.html.row_how_can_we_identify_you
import util.ControllerSpec
import util.builders.AuthBuilder.withAuthorisedUser
import util.builders.{AuthActionMock, SessionBuilder}

import scala.concurrent.ExecutionContext.Implicits.global
import scala.concurrent.Future

class RowHowCanWeIdentifyYouControllerSpec
    extends ControllerSpec
    with BeforeAndAfterEach
    with AuthActionMock {

  private val mockAuthConnector = mock[AuthConnector]
  private val mockRequestSessionData = mock[RequestSessionData]
  private val mockSubscriptionDetailsService = mock[SubscriptionDetailsService]
  private val controller = new RowHowCanWeIdentifyYouController(
    authAction(mockAuthConnector),
    mcc,
    mockRequestSessionData,
    mockSubscriptionDetailsService,
    inject[row_how_can_we_identify_you],
    new RowHowCanWeIdentifyYouFormProvider()
  )

  override protected def beforeEach(): Unit = {
    super.beforeEach()
    withAuthorisedUser(defaultUserId, mockAuthConnector)
    when(mockRequestSessionData.userSelectedOrganisationType(any[Request[AnyContent]]))
      .thenReturn(Some(CdsOrganisationType.ThirdCountrySoleTrader))
    when(mockSubscriptionDetailsService.cachedRowHowCanWeIdentifyYouChoice(any[Request[_]]))
      .thenReturn(Future.successful(None))
    when(mockSubscriptionDetailsService.cacheRowHowCanWeIdentifyYouChoice(any())(any[Request[_]]))
      .thenReturn(Future.successful(()))
    when(mockSubscriptionDetailsService.updateSubscriptionDetailsIndividual(any[Request[_]]))
      .thenReturn(Future.successful(()))
  }

  override protected def afterEach(): Unit = {
    reset(mockAuthConnector, mockRequestSessionData, mockSubscriptionDetailsService)
    super.afterEach()
  }

  "Row how can we identify you journey" should {
    "show the page for a Rest-of-World sole trader" in {
      displayForm() { result =>
        status(result) shouldBe OK
        CdsPage(contentAsString(result)).h1() shouldBe "What information can we use to confirm your identity?"
        verify(mockSubscriptionDetailsService, never()).cachedUtrMatch(any[Request[_]])
        verify(mockSubscriptionDetailsService, never()).cachedNinoMatch(any[Request[_]])
      }
    }

    "show the page for a Rest-of-World individual" in {
      when(mockRequestSessionData.userSelectedOrganisationType(any[Request[AnyContent]]))
        .thenReturn(Some(CdsOrganisationType.ThirdCountryIndividual))

      displayForm() { result =>
        status(result) shouldBe OK
        CdsPage(contentAsString(result)).h1() shouldBe "What information can we use to confirm your identity?"
      }
    }

    "show the page for a Rest-of-World partnership" in {
      when(mockRequestSessionData.userSelectedOrganisationType(any[Request[AnyContent]]))
        .thenReturn(Some(CdsOrganisationType.Partnership))
      when(mockRequestSessionData.selectedUserLocation(any[Request[AnyContent]]))
        .thenReturn(Some(UserLocation.ThirdCountry))

      displayForm() { result =>
        status(result) shouldBe OK
        CdsPage(contentAsString(result)).h1() shouldBe "What information can we use to confirm your identity?"
      }
    }

    "not show the page for a UK partnership" in {
      when(mockRequestSessionData.userSelectedOrganisationType(any[Request[AnyContent]]))
        .thenReturn(Some(CdsOrganisationType.Partnership))
      when(mockRequestSessionData.selectedUserLocation(any[Request[AnyContent]]))
        .thenReturn(Some(UserLocation.Uk))

      displayForm() { result =>
        status(result) shouldBe SEE_OTHER
        header("Location", result).value should endWith("register/matching/utr/partnership")
      }
    }

    "route a UTR selection to the UTR entry page" in {
      submitChoice("utr") { result =>
        status(result) shouldBe SEE_OTHER
        header("Location", result).value should endWith("register/matching/get-utr/third-country-sole-trader")
        verifyChoiceSaved("utr")
      }
    }

    "route a National Insurance number selection to the NINO entry page" in {
      submitChoice("nino") { result =>
        status(result) shouldBe SEE_OTHER
        header("Location", result).value should endWith("register/matching/row/get-nino")
        verifyChoiceSaved("nino")
      }
    }

    "route a user without either identifier to enter their address" in {
      submitChoice("neither") { result =>
        status(result) shouldBe SEE_OTHER
        header("Location", result).value should endWith("register/matching/address/third-country-sole-trader")
        verifyChoiceSaved("neither")
      }
    }

    "require an option before continuing" in {
      submitChoice("") { result =>
        status(result) shouldBe BAD_REQUEST
        CdsPage(contentAsString(result)).getElementsText("//ul[@class='govuk-error-summary__list']") shouldBe
          "Select the information we can use to confirm your identity"
      }
    }

    "not show the page for a non-Rest-of-World organisation type" in {
      when(mockRequestSessionData.userSelectedOrganisationType(any[Request[AnyContent]]))
        .thenReturn(Some(CdsOrganisationType.Individual))

      displayForm() { result =>
        status(result) shouldBe SEE_OTHER
        header("Location", result).value should endWith("register/matching/utr/individual")
      }
    }
  }

  private def displayForm()(test: Future[play.api.mvc.Result] => Any): Unit =
    test(controller.displayForm(atarService).apply(SessionBuilder.buildRequestWithSession(defaultUserId)))

  private def submitChoice(choice: String)(test: Future[play.api.mvc.Result] => Any): Unit =
    test(
      controller
        .submit(atarService)
        .apply(
          SessionBuilder.buildRequestWithSessionAndFormValues(
            defaultUserId,
            Map("rowHowCanWeIdentifyYouRadio" -> choice)
          )
        )
    )

  private def verifyChoiceSaved(choice: String): Unit = {
    verify(mockSubscriptionDetailsService).cacheRowHowCanWeIdentifyYouChoice(
        eqTo(RowHowCanWeIdentifyYouChoice(Some(choice)))
    )(any[Request[_]])
    verify(mockSubscriptionDetailsService, never()).cacheUtrMatch(any())(any[Request[_]])
    verify(mockSubscriptionDetailsService, never()).cacheNinoMatch(any())(any[Request[_]])
  }
}
