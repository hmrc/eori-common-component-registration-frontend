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

package uk.gov.hmrc.eoricommoncomponent.frontend.controllers

import play.api.mvc._
import uk.gov.hmrc.eoricommoncomponent.frontend.controllers.auth.AuthAction
import uk.gov.hmrc.eoricommoncomponent.frontend.controllers.routes._
import uk.gov.hmrc.eoricommoncomponent.frontend.domain._
import uk.gov.hmrc.eoricommoncomponent.frontend.domain.RowHowCanWeIdentifyYouChoice.{
  Neither => NeitherChoice,
  Nino => NinoChoice,
  Utr => UtrChoice
}
import uk.gov.hmrc.eoricommoncomponent.frontend.domain.registration.UserLocation
import uk.gov.hmrc.eoricommoncomponent.frontend.forms.RowHowCanWeIdentifyYouFormProvider
import uk.gov.hmrc.eoricommoncomponent.frontend.models.Service
import uk.gov.hmrc.eoricommoncomponent.frontend.services.SubscriptionDetailsService
import uk.gov.hmrc.eoricommoncomponent.frontend.services.cache.RequestSessionData
import uk.gov.hmrc.eoricommoncomponent.frontend.views.html.row_how_can_we_identify_you

import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}

@Singleton
class RowHowCanWeIdentifyYouController @Inject() (
  authAction: AuthAction,
  mcc: MessagesControllerComponents,
  requestSessionData: RequestSessionData,
  subscriptionDetailsService: SubscriptionDetailsService,
  rowHowCanWeIdentifyYouView: row_how_can_we_identify_you,
  rowHowCanWeIdentifyYouFormProvider: RowHowCanWeIdentifyYouFormProvider
)(implicit ec: ExecutionContext)
    extends CdsController(mcc) {

  private val rowHowCanWeIdentifyYouForm = rowHowCanWeIdentifyYouFormProvider.rowHowCanWeIdentifyYouForm
  private val rowIndividualTypes = CdsOrganisationType.rowIndividualOrganisationIds.toSet

  def displayForm(service: Service): Action[AnyContent] =
    authAction.enrolledUserWithSessionAction(service) { implicit request => (_: LoggedInUserWithEnrolments) =>
      eligibleOrganisationType match {
        case Some(_) =>
          subscriptionDetailsService.cachedRowHowCanWeIdentifyYouChoice.map { choice =>
            Ok(
              rowHowCanWeIdentifyYouView(
                rowHowCanWeIdentifyYouForm.fill(RowHowCanWeIdentifyYouChoice(choice)),
                service
              )
            )
          }
        case None => Future.successful(unsupportedJourneyRedirect(service))
      }
    }

  def submit(service: Service): Action[AnyContent] =
    authAction.enrolledUserWithSessionAction(service) { implicit request => (_: LoggedInUserWithEnrolments) =>
      eligibleOrganisationType match {
        case Some(organisationType) =>
          rowHowCanWeIdentifyYouForm.bindFromRequest().fold(
            formWithErrors =>
              Future.successful(BadRequest(rowHowCanWeIdentifyYouView(formWithErrors, service))),
            choice => submitChoice(choice, organisationType, service)
          )
        case None => Future.successful(unsupportedJourneyRedirect(service))
      }
    }

  private def submitChoice(
    choice: RowHowCanWeIdentifyYouChoice,
    organisationType: CdsOrganisationType,
    service: Service
  )(implicit
    request: Request[AnyContent]
  ): Future[Result] =
    subscriptionDetailsService.cacheRowHowCanWeIdentifyYouChoice(choice).flatMap { _ =>
      choice.rowHowCanWeIdentifyYouRadio match {
        case Some(UtrChoice) =>
          Future.successful(
            Redirect(GetUtrNumberController.form(organisationType.id, service, isInReviewMode = false))
          )
        case Some(NinoChoice) =>
          subscriptionDetailsService.updateSubscriptionDetailsIndividual
            .map(_ => Redirect(GetNinoController.displayForm(service)))
        case Some(NeitherChoice) =>
          subscriptionDetailsService.updateSubscriptionDetailsIndividual
            .map(_ => noInformationDestination(organisationType, service))
        case _ =>
          throw new IllegalArgumentException("Row identity confirmation form must contain a valid selection")
      }
    }

  private def noInformationDestination(organisationType: CdsOrganisationType, service: Service): Result =
    Redirect(SixLineAddressController.showForm(isInReviewMode = false, organisationType.id, service))

  private def eligibleOrganisationType(implicit request: Request[AnyContent]): Option[CdsOrganisationType] =
    requestSessionData.userSelectedOrganisationType.filter { orgType =>
      rowIndividualTypes.contains(orgType.id) ||
      (orgType == CdsOrganisationType.Partnership &&
        requestSessionData.selectedUserLocation.exists(UserLocation.isRow))
    }

  private def unsupportedJourneyRedirect(service: Service)(implicit request: Request[AnyContent]): Result =
    requestSessionData.userSelectedOrganisationType match {
      case Some(organisationType) =>
        Redirect(DoYouHaveAUtrNumberController.form(organisationType.id, service, isInReviewMode = false))
      case None => Redirect(ApplicationController.startRegister(service))
    }
}
