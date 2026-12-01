# NIKHIL AI

An online-first, mobile-friendly AI assistant with a Hindi/English chat interface.

## Features in this version
- Responsive chat interface
- Server-side AI chat endpoint using the OpenAI Responses API
- Conversation context kept in the browser for the current session
- API key read only from server environment variables
- Basic request size validation and rate limiting
- PWA manifest and service worker foundation

## Requirements
- Node.js 20 or newer
- An OpenAI API key with API billing/credits enabled

## Run locally
1. Install dependencies: `npm install`
2. Set the `OPENAI_API_KEY` environment variable on the server.
3. Start: `npm start`
4. Open `http://localhost:3000`

Optional: set `OPENAI_MODEL` to a model available to your API project. The default is `gpt-5.5`.

## Deploy online
Deploy this repository to a Node.js hosting service that supports environment variables and a start command:
- Build/install command: `npm install`
- Start command: `npm start`
- Add environment variable: `OPENAI_API_KEY` = your secret API key
- Optional: `OPENAI_MODEL` = a model available to your API project

Do not put the API key in `index.html`, frontend JavaScript, GitHub commits, screenshots, or chat messages. Add it only in the hosting provider's private environment-variable settings. Never commit a real `.env` file.

After deployment, open the HTTPS site on Android Chrome and use **Add to Home screen**.

## API
- `GET /api/health` — service health and whether a key is configured (does not reveal the key)
- `POST /api/chat` — JSON body: `{ "message": "Hello", "history": [] }`

## Not implemented yet
Image understanding, PDF processing, web search, voice assistant, accounts, and permission-based persistent memory still need separate implementation. Memory is not stored by this starter.

## Privacy and security
Never commit secrets or private user data. The backend has basic per-IP rate limiting, but a public production deployment should add stronger abuse protection, user authentication, usage limits, and monitoring before broad release.


## Deploy on Vercel (Android-friendly)

1. Open https://vercel.com/ in Chrome and choose **Sign Up / Continue with GitHub**.
2. Authorize Vercel to access the `panthhema-lab/NIKHIL-AI` repository.
3. In the Vercel dashboard choose **Add New → Project**, then **Import** `NIKHIL-AI`.
4. Keep the project root as `./`. Use the detected Node.js setup; the start command is `npm start`. Do not add a static output directory.
5. Before or after the first deployment, open **Project → Settings → Environment Variables** and add:
   - Name: `OPENAI_API_KEY`
   - Value: your private OpenAI API key
   - Environment: Production (also select Preview if you want preview deployments)
6. Optionally add `OPENAI_MODEL` with a model enabled for your API account. Save, then go to **Deployments** and redeploy so the new environment variable is included.
7. Open the generated `*.vercel.app` HTTPS URL and test the chat.

Keep the API key private: enter it only in Vercel Environment Variables. Do not send it in this chat or commit it to GitHub. Vercel Hobby is free for personal, non-commercial projects within its usage limits. OpenAI API usage is billed separately and is not included with ChatGPT subscriptions.
