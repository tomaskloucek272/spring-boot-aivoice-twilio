# Spring Boot Integration with ElevenLabs Backed by Twilio

This guide demonstrates how to initiate outbound AI-powered phone calls and process call results from a Spring Boot application using ElevenLabs Conversational AI and Twilio.

Imagine an AI agent that phones a customer about an overdue invoice, negotiates a payment, and your application instantly knows what was agreed, for example "250 EUR by January 3rd". This guide shows how to build exactly that with Spring Boot, ElevenLabs and Twilio. You will place an outbound call from your own code and receive the structured result of the conversation back as a webhook.

> **Note:** This guide was tested in December 2026 with Spring Boot 4.2.0. The Twilio and ElevenLabs web interfaces change from time to time, so menu names, buttons and URLs may differ slightly from what is described here.

## Architecture

Here is the architecture of what we're going to build:

<img width="800" height="538" alt="Architecture diagram" src="https://github.com/user-attachments/assets/4d2c1568-6978-4095-ae71-f6dfd13b33fa" />

The responsibilities are split between three components:

- **Spring Boot** – initiates outbound calls, processes the call results, provides customer-specific data and handles the application integration.
- **ElevenLabs** – manages the AI voice agent, speech recognition (STT), language model (LLM), text-to-speech (TTS) and conversation.
- **Twilio** – provides telephony infrastructure and connects the call to the recipient.

Spring Boot does not handle audio streaming or the actual voice conversation. ElevenLabs manages the conversation through its native Twilio integration.

---

## Table of Contents

1. [Purchasing a Twilio Phone Number](#1-purchasing-a-twilio-phone-number)
2. [Creating an AI Voice Agent in ElevenLabs](#2-creating-an-ai-voice-agent-in-elevenlabs)
3. [Triggering an Outbound Call Using the ElevenLabs REST API](#3-triggering-an-outbound-call-using-the-elevenlabs-rest-api)
4. [Handling the API Response](#4-handling-the-api-response)
5. [Spring Integration – Initiating the Call](#5-spring-integration--initiating-the-call)
   - [5.1 How the call is made in code](#51-how-the-call-is-made-in-code)
6. [Configuring Post-call Results in ElevenLabs](#6-configuring-post-call-results-in-elevenlabs)
   - [6.1 Configuring the post-call webhook in ElevenLabs](#61-configuring-the-post-call-webhook-in-elevenlabs)
   - [6.2 Configuring Data Collection in ElevenLabs](#62-configuring-data-collection-in-elevenlabs)
7. [Exposing the Callback Endpoint to the Internet](#7-exposing-the-callback-endpoint-to-the-internet)
   - [7.1 Configure and run the application](#71-configure-and-run-the-application)
   - [7.2 Set up ngrok](#72-set-up-ngrok)
   - [7.3 Start the call and receive the result callback](#73-start-the-call-and-receive-the-result-callback)
   - [7.4 How the webhook is received and verified](#74-how-the-webhook-is-received-and-verified)
8. [Summary](#8-summary)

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

During my testing (December 2026), outbound calls initiated through the native Twilio integration were automatically disconnected as soon as the recipient answered when using the ElevenLabs Free plan.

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

Once the agent and Twilio phone number are configured, let’s initiate outbound calls using the ElevenLabs REST API before we start the Spring Boot integration, to make sure everything is set up correctly.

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
  "message": "Success",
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

## 5. Spring Integration – Initiating the Call

In the previous sections we triggered an outbound call manually by calling the ElevenLabs REST API directly. Now we integrate that same REST API call into a Spring Boot application, so a call can be started from your own code instead of by hand.

This repository contains `OutboundCallController`, which exposes a `POST /calls` endpoint. When it is invoked, the application calls the ElevenLabs outbound call API (the same request you tried earlier) and makes the AI agent call the requested phone number.

**Prerequisites:** JDK 21 or newer and Maven (the repository also contains the Maven wrapper, so you can use `./mvnw` instead of `mvn`).

To run it, first clone the repository:

```bash
git clone https://github.com/tomaskloucek272/spring-boot-aivoice-twilio.git
cd spring-boot-aivoice-twilio
```

Then:

1) Set `src/main/resources/application.yaml` so the application uses your API key, your agent and your purchased phone number (the same identifiers you used in the REST API request):

```yaml
elevenlabs:
  api-key: <Your API_KEY>
  base-url: https://api.elevenlabs.io
  agent-id: <Your AGENT_ID>
  agent-phone-number-id: <Your phone number id>
  webhook:
    secret: <Your webhook HMAC secret>
```

The `webhook.secret` is required for the application to start, but it is only used for receiving call results. For now leave the placeholder, you will fill in the real value in section 7.1.

2) Compile and run:
```bash
mvn clean install
java -jar target/demo-0.0.1-SNAPSHOT.jar
```

3) Initiate the call by sending a request to your application. It forwards the values to ElevenLabs, just like the REST API request from section 3:
```bash
curl -X POST http://localhost:8080/calls \
     -H "Content-Type: application/json" \
     -d '{
       "toNumber": "<target phone_number>",
       "language": "en",
       "dynamicVariables": {
         "full_name": "John Doe",
         "city": "Prague",
         "total_outstanding": "1250 EUR"
       }
     }'
```

The response looks like this:

```json
{"success":true,"message":"Success","conversation_id":"conv_9601m96nxmfce37a8tdgpjzhfksa","callSid":"CAf21b4477ad5638ef8601fd2885b25f55"}
```

If everything was configured correctly in the previous steps, the phone will ring and the AI agent will start the conversation.

### 5.1 How the call is made in code

The integration consists of a few small classes in the `com.example.demo.call` package:

- **`ElevenLabsProperties`** – reads the `elevenlabs.*` values from `application.yaml` in a type-safe way (it is registered through `@ConfigurationPropertiesScan`).
- **`OutboundCallController`** – exposes `POST /calls`, validates the incoming request and returns the ElevenLabs response. If ElevenLabs returns an error, it is passed on as HTTP 502 together with the original message.
- **`OutboundCallRequest`** – the request body of `/calls`. The phone number must be in E.164 format (`toNumber`); `language` and `dynamicVariables` are optional.
- **`OutboundCallService`** – builds the same JSON body as the `curl` request from section 3 and sends it to ElevenLabs using Spring's `RestClient`.

The core of the service looks like this:

```java
Map<String, Object> body = new LinkedHashMap<>();
body.put("agent_id", props.agentId());
body.put("agent_phone_number_id", props.agentPhoneNumberId());
body.put("to_number", request.toNumber());
body.put("conversation_initiation_client_data", clientData); // dynamic_variables + language override

return restClient.post()
        .uri("/v1/convai/twilio/outbound-call")
        .body(body)
        .retrieve()
        .body(new ParameterizedTypeReference<>() {});
```

The `xi-api-key` header is set once when the `RestClient` is created, so the API key never appears in the request body. The mapping to the REST API request from section 3 is straightforward:

| `POST /calls` field | ElevenLabs request field |
|---|---|
| `toNumber` | `to_number` |
| `dynamicVariables` | `conversation_initiation_client_data.dynamic_variables` |
| `language` | `conversation_initiation_client_data.conversation_config_override.agent.language` |

`agent_id` and `agent_phone_number_id` always come from the configuration.

---

## 6. Configuring Post-call Results in ElevenLabs

This section covers the ElevenLabs configuration needed to receive call results in your application.

### 6.1 Configuring the post-call webhook in ElevenLabs

To receive call results (the post-call webhook), configure things in this order: first create the webhook, then assign it to the agent.

1) Create the webhook at https://elevenlabs.io/app/developers/webhooks
   - Enter a **name** for the webhook
   - Enter the **Callback URL** (the public HTTPS URL of your Spring Boot endpoint, e.g. an ngrok URL during development). If you don't have a public URL yet, enter a temporary one – you will replace it in section 7.2 once ngrok is running
   - Choose the **authentication** method (usually HMAC) and keep the generated secret for signature verification in your application
   - Finally, ElevenLabs lets you send a test event to your callback URL

   <img width="572" height="676" alt="ElevenLabs webhook configuration" src="https://github.com/user-attachments/assets/34459a13-0660-4316-bca7-a8b9a361d51b" />

2) Assign the webhook to the agent. You can do it in one of two ways:
   - **For all agents at once:** open https://elevenlabs.io/app/agents/settings and select the webhook in the **Post-Call Webhook** section
   - **For a single agent:** open the agent → **Settings** → **Post-call webhooks** and select the webhook from the dropdown

### 6.2 Configuring Data Collection in ElevenLabs

Data Collection lets the agent extract structured values from the conversation transcript (e.g. an email or an order ID), so you can process them in your application as variables.

1) Open your agent at https://elevenlabs.io/app/agents
2) Go to the **Analysis** tab
3) In the **Data collection** section, click **Add data collection**
4) For each item configure:
   - **Name** – the field name, e.g. `email`, `order_id`
   - **Data type** – `string`, `boolean`, `integer` or `number`
   - **Description** – a precise description of what the LLM should extract from the transcript

The results then appear:

- in the conversation history in ElevenLabs
- in the post-call webhook payload under `analysis.data_collection_results`, which is what your Spring Boot application receives

In this demo, add these two data collections:

| Name | Data type | Description |
|---|---|---|
| `promise_to_pay` | `integer` | The amount the customer commits to pay. If the customer refuses to pay, set `null`. |
| `promise_to_pay_date` | `string` | The date by which the customer commits to pay. If the customer refuses to pay, set `null`. |

The descriptions are instructions for the LLM, so word them precisely. The screenshots below show the configuration.

The example output in section 7.3 contains a few more items (e.g. `customer_full_name`, `identity_verification_successful`). They were configured the same way and are optional – add them only if you want to extract that information as well.

<img width="496" height="367" alt="Data collection configuration – example 1" src="https://github.com/user-attachments/assets/67e2130e-0278-48ac-9636-e74bf238a8b8" />

<img width="489" height="305" alt="Data collection configuration – example 2" src="https://github.com/user-attachments/assets/ce0fa04f-5cfe-4978-b253-62134dac41f7" />

---

## 7. Exposing the Callback Endpoint to the Internet

ElevenLabs needs to reach your application over public HTTPS to deliver the post-call webhook. Your Spring Boot app runs on `localhost:8080`, which is not reachable from the internet, so we use ngrok during development.

### 7.1 Configure and run the application

Add the webhook secret (shown when you created the webhook in ElevenLabs) to `application.yaml`:

```yaml
elevenlabs:
  api-key: <Your API_KEY>
  base-url: https://api.elevenlabs.io
  agent-id: <Your AGENT_ID>
  agent-phone-number-id: <Your phone number id>
  webhook:
    secret: <Your webhook HMAC secret>
```

Then rebuild and restart the app using the same commands as in section 5 (`mvn clean install` and `java -jar target/demo-0.0.1-SNAPSHOT.jar`).

The app listens on port `8080` and exposes:

- `POST /calls` – initiates an outbound call
- `POST /webhook` – receives post-call results from ElevenLabs (the signature is verified using the secret above)

### 7.2 Set up ngrok

**Why use ngrok?**

- It creates a secure public HTTPS tunnel to your local machine, so no server deployment, port forwarding or firewall changes are needed
- ElevenLabs requires a publicly reachable HTTPS Callback URL, and ngrok provides one in seconds
- It includes a web inspector (http://localhost:4040) where you can see and replay every incoming webhook request, which is very handy for debugging

**Setup:**

1) Create a free account at https://ngrok.com and copy your authtoken from https://dashboard.ngrok.com/get-started/your-authtoken
2) Install ngrok (macOS):
```bash
brew install ngrok
```
   On other systems, follow the installation instructions on the [ngrok download page](https://ngrok.com/download).
3) Register your authtoken (one time only):
```bash
ngrok config add-authtoken <YOUR_NGROK_AUTHTOKEN>
```
4) Start the tunnel to your Spring Boot app:
```bash
ngrok http 8080
```
5) Copy the HTTPS forwarding URL from the output, e.g.:
```text
Forwarding   https://a1b2-12-34-56-78.ngrok-free.app -> http://localhost:8080
```
6) Set the webhook **Callback URL** in ElevenLabs (https://elevenlabs.io/app/developers/webhooks) to:
```text
https://a1b2-12-34-56-78.ngrok-free.app/webhook
```

Note: with the free plan the URL changes every time you restart ngrok, so you then need to update the Callback URL in ElevenLabs.

### 7.3 Start the call and receive the result callback

With the app and ngrok both running, initiate the call using the same `curl` request as in section 5 (step 3).

Answer the call and talk to the agent. After the call ends, ElevenLabs sends a `post_call_transcription` event to your `/webhook` endpoint.

If you configured everything correctly, you should see something like this in the application log:

> **Note:** Pay attention to the `promise_to_pay` and `promise_to_pay_date` variables. During the call I promised the AI agent that I would pay 250 EUR within one week, and ElevenLabs correctly captured this in the data collection results of the JSON payload.

```text
Event type: post_call_transcription
Data collection results: {
  "customer_full_name" : {
    "data_collection_id" : "customer_full_name",
    "name" : "customer_full_name",
    "value" : "John Doe",
    "json_schema" : {
      "type" : "string",
      "description" : "The full name of the customer.",
      "enum" : null,
      "is_system_provided" : false,
      "dynamic_variable" : "",
      "allowed_values" : null,
      "allowed_values_dynamic_variable" : "",
      "constant_value" : "",
      "is_omitted" : false
    },
    "rationale" : "The agent asks, \"Am I speaking with John Doe from Prague?\" and the user confirms with \"Yes.\""
  },
  "customer_dob" : {
    "data_collection_id" : "customer_dob",
    "name" : "customer_dob",
    "value" : null,
    "json_schema" : {
      "type" : "string",
      "description" : "The date of birth of the customer (e.g., MM/DD/YYYY).",
      "enum" : null,
      "is_system_provided" : false,
      "dynamic_variable" : "",
      "allowed_values" : null,
      "allowed_values_dynamic_variable" : "",
      "constant_value" : "",
      "is_omitted" : false
    },
    "rationale" : "The conversation transcript does not contain any information about the customer's date of birth."
  },
  "identity_verification_successful" : {
    "data_collection_id" : "identity_verification_successful",
    "name" : "identity_verification_successful",
    "value" : true,
    "json_schema" : {
      "type" : "boolean",
      "description" : "Whether the customer's identity was successfully verified.",
      "enum" : null,
      "is_system_provided" : false,
      "dynamic_variable" : "",
      "allowed_values" : null,
      "allowed_values_dynamic_variable" : "",
      "constant_value" : "",
      "is_omitted" : false
    },
    "rationale" : "The agent explicitly states, \"Thank you for confirming your identity,\" after the user confirms their name."
  },
  "outstanding_balance_confirmed" : {
    "data_collection_id" : "outstanding_balance_confirmed",
    "name" : "outstanding_balance_confirmed",
    "value" : "one thousand two hundred and fifty euros",
    "json_schema" : {
      "type" : "string",
      "description" : "The outstanding balance confirmed by the customer.",
      "enum" : null,
      "is_system_provided" : false,
      "dynamic_variable" : "",
      "allowed_values" : null,
      "allowed_values_dynamic_variable" : "",
      "constant_value" : "",
      "is_omitted" : false
    },
    "rationale" : "The agent states, \"outstanding debt of one thousand two hundred and fifty euros,\" and the user proceeds with the conversation without disputing it."
  },
  "preferred_communication_method" : {
    "data_collection_id" : "preferred_communication_method",
    "name" : "preferred_communication_method",
    "value" : null,
    "json_schema" : {
      "type" : "string",
      "description" : "The customer's preferred method of communication for future correspondence.",
      "enum" : null,
      "is_system_provided" : false,
      "dynamic_variable" : "",
      "allowed_values" : null,
      "allowed_values_dynamic_variable" : "",
      "constant_value" : "",
      "is_omitted" : false
    },
    "rationale" : "The conversation transcript does not contain any discussion or mention of the customer's preferred communication method."
  },
  "payment_arrangement_discussed" : {
    "data_collection_id" : "payment_arrangement_discussed",
    "name" : "payment_arrangement_discussed",
    "value" : true,
    "json_schema" : {
      "type" : "boolean",
      "description" : "Whether payment arrangements were discussed or a payment was made.",
      "enum" : null,
      "is_system_provided" : false,
      "dynamic_variable" : "",
      "allowed_values" : null,
      "allowed_values_dynamic_variable" : "",
      "constant_value" : "",
      "is_omitted" : false
    },
    "rationale" : "The agent discusses setting up a \"promise to pay\" and the user agrees to pay a specific amount within a timeframe."
  },
  "aitem_7101m7xmma2vf49v836y70rxhzt8" : {
    "data_collection_id" : "aitem_7101m7xmma2vf49v836y70rxhzt8",
    "name" : "promise_to_pay_date",
    "value" : "January third, two thousand and twenty-seven",
    "json_schema" : {
      "type" : "string",
      "description" : "After client will commit himself to pay please get the payment date and assign it into this variable. if he will refuse then assign null here.",
      "enum" : null,
      "is_system_provided" : false,
      "dynamic_variable" : "",
      "allowed_values" : null,
      "allowed_values_dynamic_variable" : "",
      "constant_value" : "",
      "is_omitted" : false
    },
    "rationale" : "The user states \"Within one week,\" and the agent confirms this as \"by January third, two thousand and twenty-seven.\""
  },
  "aitem_5801m7xmhnsnekttc8ygd42q6qqg" : {
    "data_collection_id" : "aitem_5801m7xmhnsnekttc8ygd42q6qqg",
    "name" : "promise_to_pay",
    "value" : 250,
    "json_schema" : {
      "type" : "integer",
      "description" : "Please check the answer of the client on promise to pay...what is the amount he is about to commit himself to pay. After that please assign it into this value. If he will refuse to pay then set null here.",
      "enum" : null,
      "is_system_provided" : false,
      "dynamic_variable" : "",
      "allowed_values" : null,
      "allowed_values_dynamic_variable" : "",
      "constant_value" : "",
      "is_omitted" : false
    },
    "rationale" : "The agent states, \"The minimum amount we can accept for this promise is twenty percent of the total, which is two hundred and fifty euros,\" and the user agrees to pay."
  }
}
```

You can also inspect the incoming request in the ngrok inspector at http://localhost:4040.

### 7.4 How the webhook is received and verified

The post-call webhook is handled by `ElevenLabsWebhookController` (`POST /webhook`). It does three things:

1. **Reads the raw request body.** The signature is calculated from the exact bytes ElevenLabs sent, so the body must be read as raw text *before* any JSON parsing. If it was first parsed into an object and serialized again, the signature would not match.
2. **Verifies the signature.** ElevenLabs sends the `ElevenLabs-Signature` header in the form `t=<timestamp>,v0=<hash>`. The expected hash is an HMAC-SHA256 of `<timestamp>.<raw body>` computed with your webhook secret:

   ```java
   String signedPayload = timestamp + "." + rawBody;

   Mac hmac = Mac.getInstance("HmacSHA256");
   hmac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
   String expected = HexFormat.of().formatHex(hmac.doFinal(signedPayload.getBytes(StandardCharsets.UTF_8)));

   return MessageDigest.isEqual(
           expected.getBytes(StandardCharsets.UTF_8),
           receivedSignature.getBytes(StandardCharsets.UTF_8));
   ```

   If the header is missing or the signature does not match, the endpoint returns HTTP 401 and ignores the request. `MessageDigest.isEqual` compares the values in constant time.

3. **Processes the event.** For the `post_call_transcription` event the controller reads `data.analysis.data_collection_results` and prints it, which is the output you saw in section 7.3. This is the place where a real application would store the results, update the customer's account or schedule another call. After processing, the endpoint returns HTTP 200.

The demo does not check how old the `timestamp` is. In production, also reject requests with an old timestamp to prevent replay of captured webhooks.

---

## 8. Summary

In this guide we built a complete outbound AI calling flow:

1. **Twilio** provides the phone number and telephony infrastructure.
2. **ElevenLabs** runs the AI voice agent and the conversation itself, connected to Twilio through its native integration.
3. **Spring Boot** starts the call (`POST /calls`) by calling the ElevenLabs REST API and passes customer-specific data to the agent as dynamic variables.
4. After the call, ElevenLabs sends a **post-call webhook** to the Spring Boot `/webhook` endpoint. The application verifies its signature and reads the structured results (data collection), such as the customer's `promise_to_pay` and `promise_to_pay_date`.

We verified each step separately: first the agent in ElevenLabs, then the REST API call with `curl`, then the Spring Boot integration, and finally the webhook through ngrok.

### What to do before going to production

- **Verify the webhook signature** (HMAC) on every request and reject anything that fails the check. The demo implements this manually, as described in section 7.4; you can also reject requests with an old timestamp.
- **Make processing idempotent.** The same event can be delivered more than once, so identify the conversation by `conversation_id` and do not process it twice.
- **Persist the results** (e.g. update the customer's account or schedule another call) and return HTTP 200 only after successful processing.
- **Store only what you need.** Avoid keeping full audio recordings and transcripts unless they are really required, and consider the privacy rules that apply to recorded conversations.
- **Keep secrets out of the repository.** Use environment variables or a secrets manager for the API key and webhook secret, and replace ngrok with a stable public HTTPS endpoint.
- **Handle failures.** Check the API response and HTTP errors when initiating a call, and use the `call_initiation_failure` event to detect calls that did not start.

For details see [ElevenLabs – Post-call Webhooks](https://elevenlabs.io/docs/eleven-agents/workflows/post-call-webhooks).
