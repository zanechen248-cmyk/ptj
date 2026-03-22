const http = require("http");
const fs = require("fs");
const path = require("path");

const PORT = process.env.PORT || 3000;
const BACKEND_ORIGIN = process.env.BACKEND_ORIGIN || "";

const publicDir = path.join(__dirname, "public");

const contentTypes = {
  ".html": "text/html; charset=utf-8",
  ".css": "text/css; charset=utf-8",
  ".js": "application/javascript; charset=utf-8",
  ".json": "application/json; charset=utf-8",
  ".svg": "image/svg+xml",
};

function sendJson(res, statusCode, payload) {
  res.writeHead(statusCode, { "Content-Type": "application/json; charset=utf-8" });
  res.end(JSON.stringify(payload));
}

function readRequestBody(req) {
  return new Promise((resolve, reject) => {
    let body = "";
    req.on("data", (chunk) => {
      body += chunk.toString();
      if (body.length > 20000) {
        reject(new Error("Request body too large."));
      }
    });
    req.on("end", () => resolve(body));
    req.on("error", reject);
  });
}

function buildMockResponse(question, system) {
  const profiles = {
    yixue: {
      label: "易学体系",
      summary: "此事更适合先观其势，再决定是否推进。",
      interpretation:
        "从整体趋向看，当前局面并非停滞，而是处于蓄势阶段。问题的关键不在于马上行动，而在于判断时机是否成熟、外部条件是否真正成形。",
      signals: [
        "外部环境有变化迹象，但尚未完全明朗",
        "你的主观意愿强烈，需要避免因急切而误判",
        "短期内适合收集信息、校准方向"
      ],
      advice: [
        "先确认你真正想解决的问题，而不是只盯着表面结果",
        "为接下来四到六周预留观察窗口",
        "把情绪判断和现实条件拆开分别检查"
      ]
    },
    tarot: {
      label: "塔罗体系",
      summary: "你正在靠近答案，但需要先穿过内在的犹豫。",
      interpretation:
        "这更像是一段需要诚实面对内心的时期。外部机会存在，但真正阻挡你的并不完全是环境，而是你是否已经准备好承担改变后的新责任。",
      signals: [
        "你对变化有期待，也有防御",
        "局势正在邀请你做一次价值排序",
        "若能先厘清动机，结果会更清晰"
      ],
      advice: [
        "把最担心失去的东西写下来，你会更看清自己",
        "优先处理拖延与犹豫，而不是追求一步到位",
        "允许自己在理性评估后再做决定"
      ]
    }
  };

  const profile = profiles[system] || profiles.yixue;

  return {
    requestId: `mock_${Date.now()}`,
    system,
    systemLabel: profile.label,
    question,
    summary: profile.summary,
    interpretation: profile.interpretation,
    signals: profile.signals,
    advice: profile.advice,
    disclaimer: "结果仅供参考，请结合现实情况与专业意见做判断。",
    provider: BACKEND_ORIGIN ? "backend-fallback" : "frontend-mock"
  };
}

function proxyToBackend(req, res, body) {
  return new Promise((resolve) => {
    const target = new URL("/api/divinations", BACKEND_ORIGIN);
    const backendReq = http.request(
      {
        hostname: target.hostname,
        port: target.port,
        path: target.pathname,
        method: "POST",
        headers: {
          "Content-Type": "application/json; charset=utf-8",
          "Content-Length": Buffer.byteLength(body)
        },
        timeout: 8000
      },
      (backendRes) => {
        let responseBody = "";
        backendRes.on("data", (chunk) => {
          responseBody += chunk.toString();
        });
        backendRes.on("end", () => {
          try {
            const parsed = JSON.parse(responseBody);
            sendJson(res, backendRes.statusCode || 200, parsed);
            resolve(true);
          } catch (error) {
            resolve(false);
          }
        });
      }
    );

    backendReq.on("timeout", () => {
      backendReq.destroy();
      resolve(false);
    });

    backendReq.on("error", () => resolve(false));
    backendReq.write(body);
    backendReq.end();
  });
}

async function handleDivination(req, res) {
  try {
    const rawBody = await readRequestBody(req);
    const payload = JSON.parse(rawBody || "{}");
    const question = String(payload.question || "").trim();
    const system = String(payload.system || "").trim();

    if (question.length < 4 || question.length > 200) {
      return sendJson(res, 400, { message: "问题长度需在 4 到 200 个字符之间。" });
    }

    if (!["yixue", "tarot"].includes(system)) {
      return sendJson(res, 400, { message: "请选择有效的占卜体系。" });
    }

    if (BACKEND_ORIGIN) {
      const proxied = await proxyToBackend(req, res, rawBody);
      if (proxied) {
        return;
      }
    }

    return sendJson(res, 200, buildMockResponse(question, system));
  } catch (error) {
    return sendJson(res, 500, { message: "服务暂时不可用，请稍后重试。" });
  }
}

function serveStaticFile(res, filePath) {
  fs.readFile(filePath, (error, content) => {
    if (error) {
      res.writeHead(404, { "Content-Type": "text/plain; charset=utf-8" });
      res.end("Not Found");
      return;
    }

    const ext = path.extname(filePath);
    res.writeHead(200, {
      "Content-Type": contentTypes[ext] || "application/octet-stream"
    });
    res.end(content);
  });
}

const server = http.createServer(async (req, res) => {
  if (req.method === "POST" && req.url === "/api/divinations") {
    await handleDivination(req, res);
    return;
  }

  const targetPath = req.url === "/" ? "/index.html" : req.url;
  const filePath = path.join(publicDir, targetPath);

  if (!filePath.startsWith(publicDir)) {
    res.writeHead(403, { "Content-Type": "text/plain; charset=utf-8" });
    res.end("Forbidden");
    return;
  }

  serveStaticFile(res, filePath);
});

server.listen(PORT, () => {
  console.log(`Frontend server is running on http://localhost:${PORT}`);
});
