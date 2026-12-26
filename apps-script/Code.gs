// たんごクイズ 学習のきろく 共有用スクリプト
// スマホのアプリから送られた記録をスプレッドシートに保存し、別の端末から読み出せるようにします。
// script.google.com で「新しいプロジェクト」として作った場合、スプレッドシートは初回に自動で作られます(Google ドライブ内「たんごクイズ きろく」)。

const SHEET_NAME = "きろく";
const HEADER = ["日時", "なまえ", "ページ", "はんい", "モード", "もんすう", "正解", "所要秒", "端末ID", "記録ID", "まちがえた語(番号)"];

function sheet_() {
  // スプレッドシートに紐づいていない(script.google.com から直接作った)場合は、自動で作成して記憶する
  let ss = SpreadsheetApp.getActiveSpreadsheet();
  if (!ss) {
    const props = PropertiesService.getScriptProperties();
    const id = props.getProperty("SHEET_ID");
    if (id) { try { ss = SpreadsheetApp.openById(id); } catch (e) { ss = null; } }
    if (!ss) { ss = SpreadsheetApp.create("たんごクイズ きろく"); props.setProperty("SHEET_ID", ss.getId()); }
  }
  let sh = ss.getSheetByName(SHEET_NAME);
  if (!sh) { sh = ss.insertSheet(SHEET_NAME); }
  if (sh.getLastRow() === 0) { sh.appendRow(HEADER); sh.setFrozenRows(1); }
  else if (sh.getLastColumn() < HEADER.length) { sh.getRange(1, 1, 1, HEADER.length).setValues([HEADER]); }
  return sh;
}

// アプリから記録を受け取る(POST)
function doPost(e) {
  const lock = LockService.getScriptLock(); lock.waitLock(10000);
  try {
    const body = JSON.parse(e.postData.contents || "{}");
    const items = Array.isArray(body.items) ? body.items : [body];
    const sh = sheet_();
    const existing = new Set(sh.getLastRow() > 1 ? sh.getRange(2, 10, sh.getLastRow() - 1, 1).getValues().map(r => String(r[0])) : []);
    let added = 0;
    items.forEach(x => {
      if (!x || !x.id || existing.has(String(x.id))) return;
      sh.appendRow([new Date(Number(x.t)), x.name || "", x.w || "", x.rg || "", x.m === "listen" ? "聞いて" : "見て", Number(x.n), Number(x.r), Number(x.s || 0), x.dev || "", String(x.id), Array.isArray(x.miss) ? x.miss.join(",") : ""]);
      existing.add(String(x.id)); added++;
    });
    return json_({ ok: true, added });
  } catch (err) {
    return json_({ ok: false, error: String(err) });
  } finally { lock.releaseLock(); }
}

// 記録を読み出す(GET)  ?limit=300
function doGet(e) {
  const sh = sheet_();
  const n = sh.getLastRow() - 1;
  if (n <= 0) return json_({ ok: true, items: [] });
  const limit = Math.min(Number((e && e.parameter && e.parameter.limit) || 300), 1000);
  const start = Math.max(2, n + 2 - limit);
  const rows = sh.getRange(start, 1, n + 2 - start, 11).getValues();
  const items = rows.filter(r => r[0]).map(r => ({
    t: new Date(r[0]).getTime(), name: String(r[1]), w: String(r[2]), rg: String(r[3]), m: r[4] === "聞いて" ? "listen" : "read",
    n: Number(r[5]), r: Number(r[6]), s: Number(r[7]), dev: String(r[8]), id: String(r[9]), miss: String(r[10] || "").split(",").filter(Boolean).map(Number)
  }));
  return json_({ ok: true, items });
}

function json_(obj) {
  return ContentService.createTextOutput(JSON.stringify(obj)).setMimeType(ContentService.MimeType.JSON);
}
