const form = document.getElementById("divination-form");
const statusNode = document.getElementById("status");
const submitBtn = document.getElementById("submit-btn");
const resultSection = document.getElementById("result");
const ownKeyToggle = document.getElementById("use-own-key");
const apiKeyField = document.getElementById("api-key-field");

ownKeyToggle.addEventListener("change", () => {
  apiKeyField.classList.toggle("hidden", !ownKeyToggle.checked);
});

function renderList(elementId, items) {
  const container = document.getElementById(elementId);
  container.innerHTML = "";
  items.forEach((item) => {
    const li = document.createElement("li");
    li.textContent = item;
    container.appendChild(li);
  });
}

function renderResult(payload) {
  document.getElementById("result-system").textContent = payload.systemLabel || payload.system;
  document.getElementById("result-summary").textContent = payload.summary;
  document.getElementById("result-question").textContent = payload.question;
  document.getElementById("result-interpretation").textContent = payload.interpretation;
  document.getElementById("result-disclaimer").textContent = payload.disclaimer;

  renderList("result-signals", payload.signals || []);
  renderList("result-advice", payload.advice || []);

  resultSection.classList.remove("hidden");
  resultSection.scrollIntoView({ behavior: "smooth", block: "start" });
}

form.addEventListener("submit", async (event) => {
  event.preventDefault();

  const formData = new FormData(form);
  const question = String(formData.get("question") || "").trim();
  const system = String(formData.get("system") || "").trim();
  const useOwnKey = Boolean(formData.get("useOwnKey"));
  const apiKey = String(formData.get("apiKey") || "").trim();

  if (question.length < 4 || question.length > 200) {
    statusNode.textContent = "问题长度需在 4 到 200 个字符之间。";
    return;
  }

  if (!system) {
    statusNode.textContent = "请选择一个占卜体系。";
    return;
  }

  if (useOwnKey && !apiKey.startsWith("sk-")) {
    statusNode.textContent = "如果你选择使用自己的 OpenAI Key，请输入一个有效的 Key。";
    return;
  }

  submitBtn.disabled = true;
  statusNode.textContent = useOwnKey
    ? "正在使用你的 OpenAI 账号生成占卜结果，请稍候。"
    : "正在整理问题与体系上下文，请稍候。";

  try {
    const response = await fetch("/api/divinations", {
      method: "POST",
      headers: {
        "Content-Type": "application/json; charset=utf-8"
      },
      body: JSON.stringify({
        question,
        system,
        apiKey: useOwnKey ? apiKey : ""
      })
    });

    const payload = await response.json();

    if (!response.ok) {
      statusNode.textContent = payload.message || "发起占卜失败，请稍后再试。";
      return;
    }

    renderResult(payload);
    statusNode.textContent =
      payload.provider === "frontend-mock"
        ? "当前展示的是前端 mock 流程，已与正式接口结构对齐。"
        : payload.provider === "openai-user-key"
          ? "占卜完成，本次结果由你的 OpenAI Key 生成。"
          : payload.provider === "openai-server-key"
            ? "占卜完成，本次结果由服务端配置的 OpenAI Key 生成。"
        : "占卜完成，结果已生成。";
  } catch (error) {
    statusNode.textContent = "网络似乎有些波动，请稍后重试。";
  } finally {
    submitBtn.disabled = false;
  }
});
