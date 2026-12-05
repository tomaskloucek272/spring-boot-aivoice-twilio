# Spring-boot integration to ElevenLabs backed by Twilio

First the architecture of what we're going to build:
<img width="800" height="538" alt="image" src="https://github.com/user-attachments/assets/4d2c1568-6978-4095-ae71-f6dfd13b33fa" />

## Creating AI Voice agent in ElevenLabs

* Create account
Go to elevenlabs.io → Sign up → Choose Free plan or a paid plan for more minutes. I highly recommend "Creator" paying plan.

* Open Agents
Go to dashboard → Agents (or elevenlabs.io/app/agents).

* Create agent
Click Create agent → Choose a template or Blank → I have choosen blank.

* Set First Message
The opening line the agent says. In our case let's go with
<img width="800" height="238" alt="image" src="https://github.com/user-attachments/assets/ce44db11-a392-456c-a7d0-796baab4e3cf" />

* Write System Prompt
Define role, tone, goals, rules, and when to escalate.

* Add Knowledge Base
Upload files, paste text, or add website URLs.

* Choose Voice
Pick a voice from the library (or clone your own).
Add Tools (optional)
End call, transfer to human, language detection, custom webhooks/integrations.
Test
Use the built-in Test button and improve the prompt.
Deploy
Website widget, phone number (via Twilio), or API/SDK.


