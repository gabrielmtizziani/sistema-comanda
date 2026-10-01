import type { NextRequest } from "next/server";

export const runtime = "nodejs";
export const dynamic = "force-dynamic";

type Context = { params: Promise<{ path: string[] }> };
const MAX_BODY_BYTES = 256 * 1024;

async function limitedBody(request: NextRequest): Promise<ArrayBuffer | null> {
  if (!request.body) return null;
  const reader = request.body.getReader();
  const chunks: Uint8Array[] = [];
  let length = 0;
  while (true) {
    const { done, value } = await reader.read();
    if (done) break;
    length += value.byteLength;
    if (length > MAX_BODY_BYTES) {
      await reader.cancel();
      return null;
    }
    chunks.push(value);
  }
  const bytes = new Uint8Array(length);
  let offset = 0;
  for (const chunk of chunks) {
    bytes.set(chunk, offset);
    offset += chunk.byteLength;
  }
  return bytes.buffer;
}

async function proxy(request: NextRequest, context: Context): Promise<Response> {
  const contentLength = Number(request.headers.get("content-length"));
  if (contentLength > MAX_BODY_BYTES) {
    return Response.json({ message: "Requisição muito grande." }, { status: 413 });
  }
  const backend = process.env.API_INTERNAL_URL;
  if (!backend) {
    return Response.json({ message: "API não configurada." }, { status: 503 });
  }

  const { path } = await context.params;
  const url = new URL(`/api/v1/${path.map(encodeURIComponent).join("/")}${request.nextUrl.search}`, backend);
  if (!url.pathname.startsWith("/api/v1/")) {
    return Response.json({ message: "Rota inválida." }, { status: 400 });
  }
  const headers = new Headers();
  for (const name of ["accept", "authorization", "content-type", "cookie", "idempotency-key", "user-agent"]) {
    const value = request.headers.get(name);
    if (value !== null) headers.set(name, value);
  }
  try {
    const body = request.method === "GET" || request.method === "HEAD" ? undefined : await limitedBody(request);
    if (body === null && request.body) {
      return Response.json({ message: "Requisição muito grande." }, { status: 413 });
    }
    const upstream = await fetch(url, {
      method: request.method,
      headers,
      body,
      cache: "no-store",
      redirect: "manual",
    });

    const responseHeaders = new Headers(upstream.headers);
    for (const name of ["connection", "content-encoding", "content-length", "transfer-encoding"]) {
      responseHeaders.delete(name);
    }
    responseHeaders.set("Cache-Control", "no-store");

    return new Response(upstream.status === 204 || upstream.status === 304 ? null : upstream.body, {
      status: upstream.status,
      headers: responseHeaders,
    });
  } catch {
    return Response.json({ message: "API indisponível." }, { status: 502 });
  }
}

export { proxy as GET, proxy as POST, proxy as PUT, proxy as PATCH, proxy as DELETE };
