# Spring-boot integration to ElevenLabs backed by Twilio

First the architecture of what we're going to build:
<img width="800" height="538" alt="image" src="https://github.com/user-attachments/assets/4d2c1568-6978-4095-ae71-f6dfd13b33fa" />

## Creating AI Voice agent in ElevenLabs

* Create account
Go to elevenlabs.io → Sign up → Choose Free plan or a paid plan for more minutes. I highly recommend "Creator" paying plan.
When having Free plan, AI Voice agent having Twilio under the hood always stops the call when picking it up.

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

in our case we're going to be asking the called person to pay at least 20% of total_outstanding debt.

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



