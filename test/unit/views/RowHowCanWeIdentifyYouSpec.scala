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

package unit.views

import org.jsoup.Jsoup
import play.api.mvc.{AnyContentAsEmpty, Request}
import play.api.test.FakeRequest
import play.api.test.Helpers.contentAsString
import uk.gov.hmrc.eoricommoncomponent.frontend.forms.RowHowCanWeIdentifyYouFormProvider
import uk.gov.hmrc.eoricommoncomponent.frontend.views.html.row_how_can_we_identify_you
import util.ViewSpec

class RowHowCanWeIdentifyYouSpec extends ViewSpec {
  private val form = new RowHowCanWeIdentifyYouFormProvider().rowHowCanWeIdentifyYouForm
  private val invalidForm = form.bind(Map.empty[String, String])
  private val view = inject[row_how_can_we_identify_you]
  implicit private val request: Request[AnyContentAsEmpty.type] = withFakeCSRF(FakeRequest())

  "Row how can we identify you page" should {
    "show the approved question, explanations, choices and separator" in {
      val doc = Jsoup.parse(contentAsString(view(form, atarService)))

      doc.select("h1").text() mustBe "What information can we use to confirm your identity?"
      doc.text() must include("We can usually confirm your identity more quickly if you provide one of these.")
      doc.text() must include(
        "You will have a UTR if you have registered for Self Assessment with HMRC. For example, 1234567890."
      )
      doc.text() must include(
        "You will have a National Insurance number if you have worked in the UK. For example, QQ 12 34 56 C."
      )
      doc.select(".govuk-radios__divider").text() mustBe "or"
      doc.getElementById("row-how-can-we-identify-you-neither").parent().text() must
        include("I do not have either of these")
    }

    "show the required error when no option is selected" in {
      val doc = Jsoup.parse(contentAsString(view(invalidForm, atarService)))

      doc.select(".govuk-error-summary__list").text() mustBe
        "Select the information we can use to confirm your identity"
      doc.select("#rowHowCanWeIdentifyYouRadio-error").text() mustBe
        "Error: Select the information we can use to confirm your identity"
    }
  }
}
