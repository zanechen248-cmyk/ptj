const form = document.getElementById("divination-form");
const statusNode = document.getElementById("status");
const submitBtn = document.getElementById("submit-btn");
const resultSection = document.getElementById("result");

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

  if (question.length < 4 || question.length > 200) {
    statusNode.textContent = "问题长度需在 4 到 200 个字符之间。";
    return;
  }

  if (!system) {
    statusNode.textContent = "请选择一个占卜体系。";
    return;
  }

  submitBtn.disabled = true;
  statusNode.textContent = "正在整理问题与体系上下文，请稍候。";

  try {
    const response = await fetch("/api/divinations", {
      method: "POST",
      headers: {
        "Content-Type": "application/json; charset=utf-8"
      },
      body: JSON.stringify({ question, system })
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
        : "占卜完成，结果已生成。";
  } catch (error) {
    statusNode.textContent = "网络似乎有些波动，请稍后重试。";
  } finally {
    submitBtn.disabled = false;
  }
});
