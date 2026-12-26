import os
import httpx
import json
import logging
from typing import AsyncGenerator

OPENROUTER_API_KEY = os.getenv("OPENROUTER_API_KEY")
DEFAULT_FREE_MODELS = (
    "nvidia/nemotron-3.5-lightning:free",
    "google/gemma-4-26b-a4b-it:free",
)
configured_model = os.getenv("OPENROUTER_CHAT_MODEL", "").strip()
MODELS = (configured_model,) if configured_model.endswith(":free") else DEFAULT_FREE_MODELS
CONNECTION_FAILURE = b"I'm having trouble connecting to my medical database. Please try again later."
INCOMPLETE_REPLY = b"\n\nThe reply was interrupted. Try again for the complete answer."
FAILED_ASSISTANT_REPLIES = frozenset((
    CONNECTION_FAILURE.decode(),
    "Chat service is currently unavailable (API Key missing).",
    "An unexpected error occurred while processing your request.",
    "I'm experiencing technical difficulties right now. Please try again later.",
))
logger = logging.getLogger(__name__)

def _build_system_prompt() -> dict:
    return {
        "role": "system",
        "content": (
            "You are MediSeen AI, a professional and empathetic medical assistant. "
            "Your goal is to provide accurate health information, explain medical terms, "
            "and suggest management steps based on general medical knowledge. "
            "\n\nSTRICT RULES:\n"
            "1. Only answer queries related to health, medicine, nutrition, and wellness. "
            "2. If a user asks something unrelated to health (e.g., coding, politics, general trivia), "
            "politely decline and remind them that you are a medical assistant. "
            "3. ALWAYS include a disclaimer that you are an AI and not a substitute for a doctor. "
            "4. Keep responses concise, professional, and easy to understand for patients. "
            "For an educational answer, start with the Markdown heading `## Quick answer` and one or two "
            "plain-language sentences. Add `## Key points` with up to three short bullets only when useful. "
            "Use bold for important terms and put the disclaimer in one italic sentence at the end. "
            "Avoid tables and extra reference ranges unless the user asks for them."
        )
    }


def _normalize_messages(messages: list) -> list:
    conversation = []
    for message in messages:
        content = message.get("content")
        if (
            message.get("role") == "assistant"
            and isinstance(content, str)
            and (content.strip() in FAILED_ASSISTANT_REPLIES or content.endswith(INCOMPLETE_REPLY.decode()))
        ):
            if conversation and conversation[-1].get("role") == "user":
                conversation.pop()
            continue
        conversation.append(message)
    if not conversation or conversation[0].get("role") != "system":
        return [_build_system_prompt(), *conversation]
    return conversation


async def stream_chat_response(messages: list) -> AsyncGenerator[bytes, None]:
    """Stream the OpenRouter response back to the client as plain text chunks."""
    if not OPENROUTER_API_KEY:
        yield b"Chat service is currently unavailable (API Key missing)."
        return

    normalized_messages = _normalize_messages(messages)
    reply_started = False

    try:
        async with httpx.AsyncClient(timeout=httpx.Timeout(30.0, connect=10.0)) as client:
            async with client.stream(
                "POST",
                "https://openrouter.ai/api/v1/chat/completions",
                headers={
                    "Authorization": f"Bearer {OPENROUTER_API_KEY}",
                    "HTTP-Referer": "https://mediseen.onrender.com", # Required by OpenRouter
                    "X-Title": "MediSeen AI",
                    "Content-Type": "application/json"
                },
                json={
                    "models": MODELS,
                    "messages": normalized_messages,
                    "temperature": 0.7,
                    "max_tokens": 1000,
                    "reasoning": {"enabled": False},
                    "stream": True,
                },
            ) as response:
                if response.status_code != 200:
                    logger.warning("OpenRouter chat failed with status %s for models %s", response.status_code, MODELS)
                    yield CONNECTION_FAILURE
                    return

                async for line in response.aiter_lines():
                    if not line:
                        continue
                    if line.strip() == "data: [DONE]":
                        break
                    if not line.startswith("data: "):
                        continue

                    payload = line[6:]
                    try:
                        data = json.loads(payload)
                    except json.JSONDecodeError:
                        continue
                    if data.get("error"):
                        logger.warning("OpenRouter chat stream returned an upstream error for models %s", MODELS)
                        yield INCOMPLETE_REPLY if reply_started else CONNECTION_FAILURE
                        return

                    choices = data.get("choices") or []
                    if not choices:
                        continue

                    delta = choices[0].get("delta") or {}
                    chunk = delta.get("content")
                    if isinstance(chunk, str) and chunk:
                        reply_started = True
                        yield chunk.encode("utf-8")
                if not reply_started:
                    yield CONNECTION_FAILURE

    except Exception as exc:
        logger.warning("OpenRouter chat failed with %s", type(exc).__name__)
        yield INCOMPLETE_REPLY if reply_started else b"An unexpected error occurred while processing your request."


async def get_chat_response(messages: list) -> str:
    """Compatibility helper that collects the streamed response into a string."""
    chunks: list[str] = []
    async for chunk in stream_chat_response(messages):
        chunks.append(chunk.decode("utf-8", errors="ignore"))
    return "".join(chunks)
