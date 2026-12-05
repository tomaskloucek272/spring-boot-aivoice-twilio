# Spring Boot Integration with ElevenLabs Backed by Twilio

First, here is the architecture of what we're going to build:

<img width="800" height="538" alt="Architecture diagram" src="https://github.com/user-attachments/assets/4d2c1568-6978-4095-ae71-f6dfd13b33fa" />

---

## Purchasing a Twilio Phone Number

Before creating your ElevenLabs AI Voice Agent, you need a Twilio account and a phone number for outbound calls.

* **Create a Twilio account:** Go to [twilio.com](https://www.twilio.com/try-twilio) and sign up.
* **Upgrade your account:** Upgrade to a **Pay-as-you-go** account and add funds. A free trial is useful for exploring Twilio, but production phone number provisioning and outbound calling come with restrictions.
* **Buy a phone number:** Open [Twilio Console – Phone Numbers](https://console.twilio.com/us1/develop/phone-numbers/manage/incoming) and navigate to **Communications → Numbers & senders → Set up a new phone number**.
* **Choose your number:** Select the country and make sure the number supports **Voice** capability (SMS capability is not required for this integration).
* **Purchase the number:** Select an available number and complete the purchase. Depending on the country, Twilio may require additional regulatory information or identity verification.
* **Keep your Twilio credentials:** Save the following values for connecting Twilio to ElevenLabs:
  * **Account SID**
  * **Auth Token**
  * **Purchased phone number** (in E.164 format, e.g., `+420XXXXXXXXX`)
* **Tip for fast setup (US number & Geo Permissions):** Buying a US number (`+1...`) is the fastest way to get started because it does not require lengthy local regulatory verification. If you use a US number to call international numbers (such as `+420...`), make sure to enable the destination countries in **Twilio Console → Voice → Settings → Geo Permissions**.
* **Note on Twilio webhooks:** You do **not** need to configure any Voice URL or TwiML webhooks in Twilio manually — ElevenLabs sets them up automatically once you import the number.

---

## Creating an AI Voice Agent in ElevenLabs

* **Create an account:** Go to [elevenlabs.io](https://elevenlabs.io), sign up, and choose a paid plan (the **Creator** plan is recommended). On the Free plan, outbound Twilio calls automatically disconnect as soon as the recipient picks up.

* **Connect your Twilio phone number to ElevenLabs:**
  Once your ElevenLabs account is ready, import your purchased Twilio phone number:
  * **Open Phone Numbers:** Go to [ElevenLabs Dashboard – Phone Numbers](https://elevenlabs.io/app/agents/phone-numbers) and click **Import a phone number from Twilio**.
  * **Enter Twilio credentials:** Fill in the required fields:
    * **Label:** Any friendly name (e.g., `Twilio Outbound`)
    * **Phone Number:** Your Twilio number in E.164 format (e.g., `+1XXXXXXXXXX` or `+420XXXXXXXXX`)
    * **Twilio Account SID:** Copied from your Twilio Console
    * **Twilio Auth Token:** Copied from your Twilio Console
  * **Copy Phone Number ID:** After importing, copy the generated `phone_number_id` (starts with `phnum_...`) — you will need it when triggering outbound calls via the API.

* **Open Agents:** Go to **Dashboard → Agents** (or [elevenlabs.io/app/agents](https://elevenlabs.io/app/agents)).

* **Create an agent:** Click **Create agent**, choose a template or **Blank** (this guide uses **Blank**).

* **Set First Message:** Define the opening line the agent says when the call is answered:

<img width="800" height="218" alt="Agent First Message configuration" src="https://github.com/user-attachments/assets/ce44db11-a392-456c-a7d0-796baab4e3cf" />

* **Write System Prompt:** Define the agent's role, tone, goals, rules, and escalation criteria. You can pass dynamic parameters when invoking the AI agent via the REST API using the `{{ param_name }}` syntax:

<img width="1490" height="610" alt="Agent System Prompt configuration" src="https://github.com/user-attachments/assets/90ff3fa2-fecc-4a49-9792-a643202748f8" />

As shown above, the agent asks the recipient to pay at least 20% of `total_outstanding` debt. To invoke the configured AI Voice Agent and trigger an outbound call, send the following request:

```bash
curl -X POST "[https://api.elevenlabs.io/v1/convai/twilio/outbound-call](https://api.elevenlabs.io/v1/convai/twilio/outbound-call)" \
  -H "xi-api-key: <YOUR_API_KEY>" \
  -H "Content-Type: application/json" \
  -d '{
    "agent_id": "<YOUR_AGENT_ID>",
    "agent_phone_number_id": "<YOUR_PHONE_NUMBER_ID>",
    "to_number": "+420XXXXXXXXX",
    "conversation_initiation_client_data": {
      "dynamic_variables": {
        "full_name": "John Doe",
        "city": "Prague",
        "total_outstanding": "1250 EUR"
      },
      "conversation_config_override": {
        "agent": {
          "language": "en"
        }
      }
    }
  }'
