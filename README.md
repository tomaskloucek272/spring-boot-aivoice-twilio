
# Spring Boot Integration with ElevenLabs Backed by Twilio

This guide demonstrates how to initiate outbound AI-powered phone calls from a Spring Boot application using ElevenLabs Conversational AI and Twilio.

## Architecture

Here is the architecture of what we're going to build:

<img width="800" height="538" alt="Architecture diagram" src="https://github.com/user-attachments/assets/4d2c1568-6978-4095-ae71-f6dfd13b33fa" />

The responsibilities are split between three components:

- **Spring Boot** – initiates outbound calls, provides customer-specific data and handles the application integration.
- **ElevenLabs** – manages the AI voice agent, speech recognition (STT), language model (LLM), text-to-speech (TTS) and conversation.
- **Twilio** – provides telephony infrastructure and connects the call to the recipient.

Spring Boot does not handle audio streaming or the actual voice conversation. ElevenLabs manages the conversation through its native Twilio integration.

---

## 1. Purchasing a Twilio Phone Number

Before creating your ElevenLabs AI Voice Agent, you need a Twilio account and a phone number for outbound calls.

### Create a Twilio account

Go to [Twilio](https://www.twilio.com/try-twilio) and create an account.

### Upgrade your account

For production usage, upgrade your account to a paid Pay-as-you-go plan and add funds.

A free trial can be useful for initial experimentation, but it comes with restrictions, including limitations on verified destination numbers and trial calling.

See [Twilio Account Billing](https://www.twilio.com/en-us/pricing).

### Buy a phone number

Open [Twilio Console – Phone Numbers](https://console.twilio.com/us1/develop/phone-numbers/manage/incoming).

Navigate to:

**Communications → Numbers & senders → Set up a new phone number**

Choose the country and make sure the number supports:

- **Voice** – required for this integration.
- **SMS** – not required for this integration.

Select an available number and complete the purchase.

Depending on the country, Twilio may require additional regulatory information, an address or identity verification.

### Keep your Twilio credentials

You will need the following credentials when connecting Twilio to ElevenLabs:

- **Account SID** – your Twilio account identifier.
- **Auth Token** – your Twilio authentication secret.
- **Purchased phone number** – in E.164 format, e.g. `+420XXXXXXXXX`.

**Security recommendation:** Instead of using your account-wide Auth Token, consider creating a dedicated Twilio API Key with appropriately restricted permissions.

In that case, use:

- API Key SID (starts with `SK`)
- API Key Secret

ElevenLabs accepts either the Account SID/Auth Token pair or the API Key SID/Secret pair.

### Configure Geographic Permissions

If you intend to call international numbers, make sure the destination countries are enabled in:

**Twilio Console → Voice → Settings → Geo Permissions**

For example, if you purchase a US number (`+1...`) and want to call Czech numbers (`+420...`), enable the Czech Republic as a destination country.

Geographic Permissions control which destination countries your Twilio account is allowed to call. They are separate from the country in which your phone number was purchased.

See [Twilio – Geographic Permissions](https://help.twilio.com/articles/223180228-International-Voice-Dialing-Geographic-Permissions-and-How-They-Work).

### Note on Twilio webhooks

When using the native ElevenLabs Twilio integration described in this guide, you do not need to configure Voice URLs or TwiML webhooks manually in Twilio.

ElevenLabs automatically configures the necessary telephony settings when you import the phone number.

This is different from the advanced Twilio integration where you manage Twilio call routing and TwiML yourself.

---

## 2. Creating an AI Voice Agent in ElevenLabs

### Create an account

Go to [ElevenLabs](https://elevenlabs.io) and create an account.

Make sure your subscription supports the Conversational AI and telephony features you intend to use.

**Important – Free Plan Limitation (Observed Behavior):**

During my testing, outbound calls initiated through the native Twilio integration were automatically disconnected as soon as the recipient answered when using the ElevenLabs Free plan.

After upgrading to a paid subscription, the calls worked as expected.

Therefore, a paid ElevenLabs subscription is required for this setup based on my testing experience.

Check the current [ElevenLabs pricing](https://elevenlabs.io/pricing) and plan limitations before deployment.

### Connect your Twilio phone number to ElevenLabs

Once your Twilio account and phone number are ready, import the number into ElevenLabs.

Open [ElevenLabs Dashboard – Phone Numbers](https://elevenlabs.io/app/agents/phone-numbers).

Click **Import a phone number from Twilio**.

Fill in the following fields:

- **Label:** Any friendly name (e.g. `Twilio Outbound`).
- **Phone Number:** Your Twilio number in E.164 format (e.g. `+1XXXXXXXXXX` or `+420XXXXXXXXX`).
- **Twilio Account SID:** Your Twilio Account SID.
- **Twilio Auth Token:** Your Twilio Auth Token.

Alternatively, use the API Key SID and API Key Secret if supported by the import form.

Complete the import.

ElevenLabs will validate the Twilio credentials and configure the required telephony settings.

### Understand phone number types

ElevenLabs supports two types of Twilio caller numbers with different capabilities:

| Number type | Outbound calls | Inbound calls |
|---|---|---|
| Purchased Twilio phone number | Yes | Yes |
| Verified Twilio Caller ID | Yes | No |

A purchased phone number is recommended if you need both inbound and outbound functionality.

A verified Caller ID is sufficient if you only need outbound calls and want to use an existing verified business number.

During phone number import, ElevenLabs detects the capabilities of the number based on its configuration in Twilio.

### Copy the Phone Number ID

After importing the number, copy the generated `phone_number_id`.

You will need this identifier when triggering outbound calls through the ElevenLabs REST API.

Do not confuse it with the actual telephone number.

### Create an AI Voice Agent

Open:

[ElevenLabs Dashboard – Agents](https://elevenlabs.io/app/agents)

Click **Create agent** and choose a template or **Blank**.

This guide uses a Blank agent.

### Configure the First Message

Define the opening sentence the agent says when the recipient answers the phone.

For example:

```text
Hello, my name is Alex. I am calling on behalf of Example Company.
Am I speaking with {{ full_name }}?
```

The First Message is important because the agent initiates the conversation when an outbound call is answered.

<img width="800" height="218" alt="Agent First Message configuration" src="https://github.com/user-attachments/assets/ce44db11-a392-456c-a7d0-796baab4e3cf" />

### Configure the System Prompt

Define the agent's role, tone, objectives, conversation rules and escalation criteria.

For example, a payment reminder agent might have the following objectives:

- Identify the recipient before discussing account-specific information.
- Explain the outstanding balance.
- Ask whether the recipient can make a payment.
- Negotiate an agreed payment amount.
- Escalate disputes or requests for a human representative.

You can pass customer-specific parameters when invoking the agent through the REST API.

Use the `{{ param_name }}` syntax to reference dynamic variables in the prompt.

<img width="1490" height="610" alt="Agent System Prompt configuration" src="https://github.com/user-attachments/assets/90ff3fa2-fecc-4a49-9792-a643202748f8" />

For example, the agent can use:

```text
The customer's name is {{ full_name }}.
The customer's city is {{ city }}.
The outstanding balance is {{ total_outstanding }}.

Your objective is to negotiate a payment of at least 20%
of the outstanding balance.
```

The actual values will be supplied by Spring Boot when initiating the call.

**Important:** Dynamic variable names must match the placeholders defined in the agent prompt.

### Configure Agent Security Settings

Open the agent's **Security** settings.

ElevenLabs allows you to control which configuration values can be overridden at runtime.

If you intend to override agent settings through the API, enable the corresponding permissions.

For the example in this guide, enable the `language` override.

You only need to enable other overrides if you actually intend to use them.

Dynamic variables are the preferred mechanism for passing customer-specific context.

See [ElevenLabs – Configuration Overrides](https://elevenlabs.io/docs/eleven-agents/customization/personalization/overrides).

### Save and test your agent

Before integrating Spring Boot, test the agent directly in ElevenLabs.

Verify:

- The agent starts with the expected First Message.
- Dynamic variables are resolved correctly.
- The agent follows the configured System Prompt.
- The voice and language are correct.
- The agent handles interruptions and unexpected answers appropriately.

---

## 3. Triggering an Outbound Call Using the ElevenLabs REST API

Once the agent and Twilio phone number are configured, you can initiate outbound calls using the ElevenLabs API.

### Required identifiers

You need three important values:

| Parameter | Description |
|---|---|
| `agent_id` | ElevenLabs AI Voice Agent identifier |
| `agent_phone_number_id` | Imported Twilio phone number identifier |
| `to_number` | Recipient's phone number in E.164 format |

You can find the agent ID in your ElevenLabs agent configuration.

The phone number ID is available in the ElevenLabs Phone Numbers dashboard.

### REST API request

The following example initiates an outbound call and passes customer-specific information to the agent.

```bash
curl -X POST "https://api.elevenlabs.io/v1/convai/twilio/outbound-call" \
  -H "xi-api-key: <YOUR_ELEVENLABS_API_KEY>" \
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

### Understanding the request

**Authentication**

```http
xi-api-key: <YOUR_ELEVENLABS_API_KEY>
```

Use your ElevenLabs API key. Keep it secret and never expose it in frontend applications or public repositories.

**Agent identification**

```json
{
  "agent_id": "<YOUR_AGENT_ID>",
  "agent_phone_number_id": "<YOUR_PHONE_NUMBER_ID>",
  "to_number": "+420XXXXXXXXX"
}
```

These fields identify which agent should make the call, which Twilio number should be used and who should receive the call.

**Dynamic variables**

```json
{
  "dynamic_variables": {
    "full_name": "John Doe",
    "city": "Prague",
    "total_outstanding": "1250 EUR"
  }
}
```

Dynamic variables provide customer-specific context to the AI agent.

The agent can reference these values in its System Prompt using:

```text
{{ full_name }}
{{ city }}
{{ total_outstanding }}
```

This allows you to reuse a single AI agent for multiple customers without having to create a separate agent for each customer.

**Conversation configuration override**

```json
{
  "conversation_config_override": {
    "agent": {
      "language": "en"
    }
  }
}
```

This allows you to override selected agent configuration values for an individual call.

Make sure the corresponding override is enabled in the agent's Security settings.

---

## 4. Handling the API Response

A successful API request returns a response similar to:

```json
{
  "success": true,
  "message": "Call initiated successfully",
  "conversation_id": "conv_123456789",
  "callSid": "CA123456789"
}
```

The response contains:

| Field | Description |
|---|---|
| `success` | Whether the call initiation request was successful |
| `message` | Status message |
| `conversation_id` | ElevenLabs conversation identifier |
| `callSid` | Twilio call identifier |

**Important:** A successful API response means the call initiation request was accepted. It does not necessarily mean that the recipient answered the phone or that the conversation completed successfully.

You can use `conversation_id` to identify and track the conversation in ElevenLabs.

You can use `callSid` to correlate the call with Twilio.

Always handle unsuccessful API responses and HTTP errors in your application.

The API can return validation errors (HTTP 422), authentication errors and other failures depending on the request and account configuration.

See [ElevenLabs Outbound Call API Reference](https://elevenlabs.io/docs/api-reference/integrations/twilio/outbound-call).

---

## 5. Receiving Call Results Through Webhooks (Optional)

Initiating a call is only one part of the integration.

In a real application, you will probably also want to know what happened during the conversation.

For example, after a call finishes, your Spring Boot application might need to:

- Store the conversation transcript.
- Retrieve the conversation summary.
- Determine whether the customer agreed to make a payment.
- Update the customer's account status.
- Schedule another call if necessary.
- Store conversation metadata for reporting.

ElevenLabs provides **Post-call Webhooks** for this purpose.

Configure a webhook endpoint in your ElevenLabs workspace.

For example:

```text
https://your-domain.com/api/webhooks/elevenlabs
```

The post-call webhook configuration supports events such as:

- `post_call_transcription` – conversation transcript, analysis and metadata.
- `post_call_audio` – conversation audio, if enabled.
- `call_initiation_failure` – information about unsuccessful call initiation.

The webhook sends a POST request to your application after the relevant event occurs.

Your endpoint should:

1. Receive the webhook.
2. Verify its HMAC signature using the configured webhook secret.
3. Identify the conversation using `conversation_id`.
4. Process the transcript and analysis.
5. Persist the relevant information.
6. Return HTTP 200 after successful processing.

Make sure to implement signature validation, idempotency and appropriate error handling.

For production deployments, avoid storing full audio recordings or transcripts unless they are actually required.

See [ElevenLabs – Post-call Webhooks](https://elevenlabs.io/docs/eleven-agents/workflows/post-call-webhooks).

---

## 6. Production Considerations

Before deploying this integration into production, consider the following.

### API credentials

Never hardcode ElevenLabs or Twilio credentials in source code.

Use environment variables, a secret manager or your application's existing secrets-management solution.

### Phone number formatting

Always use E.164 format for recipient phone numbers.

For example:

```text
+420XXXXXXXXX
+441234567890
+12025550123
```

Validate phone numbers before initiating calls.

### Rate limits and call costs

Both ElevenLabs and Twilio have their own pricing models, usage limits and API restrictions.

Consider:

- ElevenLabs conversational AI usage.
- Voice generation and speech recognition usage.
- Twilio outbound call charges.
- Destination country pricing.
- Concurrent call limits.
- API rate limits.

Check the current pricing before running large-scale outbound campaigns.

### Privacy and compliance

If you use this integration for customer communication, especially payment reminders or debt collection, make sure your application and agent comply with applicable regulations.

Pay particular attention to:

- GDPR and lawful processing of personal data.
- Rules governing automated outbound calls.
- Permitted calling hours and contact restrictions.
- Identity verification before disclosing account-specific information.
- Protection against disclosing financial information to third parties.
- Recording notification and applicable consent requirements.
- Data retention and deletion policies.

Do not allow the agent to disclose outstanding balances before verifying the recipient's identity.

---

## 7. Official Documentation

Useful references for this integration:

- [ElevenLabs – Twilio Native Integration](https://elevenlabs.io/docs/eleven-agents/phone-numbers/twilio-integration/native-integration)
- [ElevenLabs – Outbound Call API](https://elevenlabs.io/docs/api-reference/integrations/twilio/outbound-call)
- [ElevenLabs – Import Phone Number](https://elevenlabs.io/docs/api-reference/phone-numbers/create)
- [ElevenLabs – Dynamic Variables and Personalization](https://elevenlabs.io/docs/eleven-agents/customization/personalization)
- [ElevenLabs – Configuration Overrides](https://elevenlabs.io/docs/eleven-agents/customization/personalization/overrides)
- [ElevenLabs – Post-call Webhooks](https://elevenlabs.io/docs/eleven-agents/workflows/post-call-webhooks)
- [Twilio – Voice Geographic Permissions](https://help.twilio.com/articles/223180228-International-Voice-Dialing-Geographic-Permissions-and-How-They-Work)
- [Twilio – Phone Numbers](https://www.twilio.com/en-us/phone-numbers)

---

## Summary

The integration consists of three main components:

1. **Twilio** provides the telephone number and telephony infrastructure.
2. **ElevenLabs** provides the AI voice agent and manages the actual conversation.
3. **Spring Boot** initiates outbound calls, supplies customer-specific context and optionally processes post-call results.

The key advantage is that Spring Boot does not need to implement telephony, audio streaming, speech recognition or speech synthesis.

It only needs to communicate with the ElevenLabs REST API and, optionally, receive post-call webhooks.
