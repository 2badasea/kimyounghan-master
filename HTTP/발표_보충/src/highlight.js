// <script type="text/plain" class="src" data-lang="java"> 안의 코드를 꺼내 하이라이트한 <pre> 로 바꾼다
(function () {
  const esc = (s) => s.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");
  const KW = /\b(public|private|protected|class|extends|return|new|if|else|throw|try|final|void|static|const|await|async|this|null|true|false)\b/g;
  function hl(line) {
    // 주석 분리
    let code = line, cm = "";
    const i = line.indexOf("//");
    if (i >= 0 && !/https?:$/.test(line.slice(0, i))) { code = line.slice(0, i); cm = line.slice(i); }
    let out = "", rest = code;
    const parts = rest.split(/("(?:[^"\\]|\\.)*"|'(?:[^'\\]|\\.)*'|`[^`]*`)/);
    parts.forEach((p, k) => {
      if (k % 2 === 1) { out += '<span class="st">' + esc(p) + "</span>"; return; }
      let e = esc(p);
      // 키워드를 먼저 감싼다 — 뒤에 넣은 span 의 class 속성이 다시 키워드로 잡히지 않게
      e = e.replace(KW, '<span class="kw">$1</span>');
      e = e.replace(/(@\w+)/g, '<span class="an">$1</span>');
      out += e;
    });
    if (cm) out += '<span class="cm">' + esc(cm) + "</span>";
    return out;
  }
  document.querySelectorAll("script.src").forEach((s) => {
    const lines = s.textContent.replace(/^\n/, "").replace(/\s+$/, "").split("\n");
    const pre = document.createElement("pre");
    pre.innerHTML = lines.map(hl).join("\n");
    if (s.dataset.size) pre.style.fontSize = s.dataset.size;
    s.replaceWith(pre);
  });
})();
