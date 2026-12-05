# Spring-boot integration to ElevenLabs backed by Twilio

First the architecture of what we're going to build:
<img width="800" height="538" alt="image" src="https://github.com/user-attachments/assets/4d2c1568-6978-4095-ae71-f6dfd13b33fa" />

## Purchasing a Twilio Phone Number

Before creating your ElevenLabs AI Voice Agent, you need a Twilio account and a phone number that will be used for outbound calls.

* **Create a Twilio account** Go to [twilio.com](https://www.twilio.com/try-twilio) and sign up.

* **Upgrade your account** Upgrade to a Pay-as-you-go account and add funds. A free trial is useful for exploring Twilio, but production phone number provisioning and outbound calling have additional restrictions.

* **Buy a phone number** Open [Twilio Console – Phone Numbers](https://console.twilio.com/us1/develop/phone-numbers/manage/incoming) and navigate to Communications → Numbers & senders → Set up a new phone number.

* **Choose your number** Select the country and make sure the number supports **Voice** capability. SMS capability is not required for this integration.

* **Purchase the number** Select an available number and complete the purchase. Depending on the country, Twilio may require additional regulatory information or identity verification.

* **Keep your Twilio credentials** You will need the following information later when connecting Twilio to ElevenLabs:
  * Account SID
  * Auth Token
  * Purchased phone number (in E.164 format, e.g. `+420XXXXXXXXX`)

* **Tip for fast setup (US number & Geo Permissions)** Buying a US number (`+1...`) is the fastest way to get started because it does not require lengthy local regulatory verification. If you use a US number to call international numbers (such as `+420...`), make sure to enable the destination countries in **Twilio Console → Voice → Settings → Geo Permissions**.

* **Note on Twilio webhooks** You do **not** need to configure any Voice URL or TwiML webhooks in Twilio manually — ElevenLabs will set them up automatically once you import the number.


## Creating AI Voice agent in ElevenLabs

* Create account
  Go to elevenlabs.io → Sign up → Choose Free plan or a paid plan for more minutes. I highly recommend "Creator" paying plan.
  When having Free plan, AI Voice agent having Twilio under the hood always stops the call when picking it up.

* **Connecting Twilio Phone Number to ElevenLabs**
  Once your ElevenLabs account is ready, import your purchased Twilio phone number:
  * **Open Phone Numbers:** Go to [ElevenLabs Dashboard – Phone Numbers](https://elevenlabs.io/app/agents/phone-numbers) and click **Import a phone number from Twilio**.
  * **Enter Twilio credentials:** Fill in the required fields:
    * **Label:** Any friendly name (e.g., `Twilio Outbound`)
    * **Phone Number:** Your Twilio number in E.164 format (e.g., `+1XXXXXXXXXX` or `+420XXXXXXXXX`)
    * **Twilio Account SID:** Copied from your Twilio Console
    * **Twilio Auth Token:** Copied from your Twilio Console
  * **Copy Phone Number ID:** After importing, copy the generated `phone_number_id` (starts with `phnum_...`) — you will need it when triggering outbound calls via the API.

* Open Agents
Go to dashboard → Agents (or [elevenlabs.io/app/agents](https://elevenlabs.io/app/agents)).

* Create agent
Click Create agent → Choose a template or Blank → I have choosen blank.

* Set First Message
The opening line the agent says. In our case let's go with
<img width="800" height="218" alt="image" src="https://github.com/user-attachments/assets/ce44db11-a392-456c-a7d0-796baab4e3cf" />

* Write System Prompt
Define role, tone, goals, rules, and when to escalate. You can pass parameters when invoking AI agent via REST API.
format is: {{ param_name }}

<img width="1490" height="610" alt="image" src="https://github.com/user-attachments/assets/90ff3fa2-fecc-4a49-9792-a643202748f8" />

as you can see we're going to be asking the called person to pay at least 20% of total_outstanding debt. To invoke such configured AI Voice agent 
in order to make him call someone use:

```bash
curl -X POST "https://api.elevenlabs.io/v1/convai/twilio/outbound-call" \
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
```

### Where to find the required IDs

| Value | Where to find it |
|-------|------------------|
| **API Key** (`xi-api-key`) | Dashboard → **Developers** → **API Keys** → Create new key<br>Direct link: [elevenlabs.io/app/settings/api-keys](https://elevenlabs.io/app/settings/api-keys) |
| **Agent ID** | Agents list → open your agent → the ID is in the URL<br>Or via API: [GET /v1/convai/agents](https://elevenlabs.io/docs/api-reference/agents/list) |
| **Agent Phone Number ID** | Dashboard → **Agents** → **Phone Numbers**<br>After importing a Twilio number you’ll see `phone_number_id` (starts with `phnum_...`)<br>Or via API: [GET /v1/convai/phone-numbers](https://elevenlabs.io/docs/eleven-agents/api-reference/phone-numbers/list) |

**Quick tips:**
- Copy the API key right after creating it — you can see the full key only once.
- Agent ID is also visible when you open the agent and look at the browser URL.
- Phone Number ID appears after you successfully import a Twilio number into ElevenLabs.




