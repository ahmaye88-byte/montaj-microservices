/*
 * Montaj web interface.
 * Every request goes to the API Gateway (same address as this page), for example:
 *   GET  /api/orders            -> Order Service
 *   POST /api/stages            -> Stage Service (which checks the order in the Order Service)
 * The page itself has no data: everything is read from the three microservices
 *   (Order, Stage and AI Montage Service).
 */

// ---------- small helpers ----------
const view = document.getElementById('view');
const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const orderCode = id => 'M-' + (1000 + Number(id));
const fmtDate = d => d ? new Date(d).toLocaleDateString('ar-EG-u-nu-latn', { day: 'numeric', month: 'long' }) : '—';

/** Calls the API Gateway and returns the JSON, or throws the error message sent by the service. */
async function api(method, url, body) {
  const res = await fetch(url, {
    method,
    headers: body ? { 'Content-Type': 'application/json' } : {},
    body: body ? JSON.stringify(body) : undefined
  });
  const data = await res.json().catch(() => null);
  if (!res.ok) {
    const msg = (data && (data.message || data.error)) || ('HTTP ' + res.status);
    throw new Error(arabic(msg) + ' (' + res.status + ')');
  }
  return data;
}

/** Arabic text for the error messages that the services send in English. */
function arabic(msg) {
  if (/revision rounds are used/.test(msg)) return 'خلصت جولات التعديل المشمولة. أي جولة إضافية بدها موافقة المزوّد';
  if (/already approved/.test(msg)) return 'المرحلة موافق عليها ومقفولة';
  if (/Order \d+ not found/.test(msg)) return 'الطلب مش موجود بخدمة الطلبات';
  if (/Order Service is not available/.test(msg)) return 'خدمة الطلبات واقفة هلأ، جرّب بعد شوي';
  if (/Stage Service is not available/.test(msg)) return 'خدمة المراحل واقفة هلأ، جرّب بعد شوي';
  if (/stages cannot be added/.test(msg)) return 'الطلب مش نشط، ما بنقدر نضيف مراحل';
  return msg;
}

function toast(msg, isError) {
  const t = document.getElementById('toast');
  t.textContent = msg;
  t.className = 'toast' + (isError ? ' error' : '');
  t.hidden = false;
  clearTimeout(toast.timer);
  toast.timer = setTimeout(() => (t.hidden = true), 5000);
}

// ---------- labels ----------
const SERVICES = {
  MOTION_GRAPHICS: { name: 'موشن جرافيك', color: 'var(--primary)', stages: ['الفكرة', 'السكربت', 'التعليق الصوتي', 'المشاهد', 'الأنيميشن', 'التسليم'] },
  VIDEO_EDITING: { name: 'مونتاج فيديو', color: 'var(--info)', stages: ['استلام المواد', 'المونتاج الأول', 'المونتاج النهائي', 'التسليم'] },
  AI_PRODUCT_VIDEO: { name: 'فيديو منتجات AI', color: 'var(--success)', stages: ['الفكرة', 'توليد الفيديو', 'المراجعة', 'التسليم'] }
};
const STATUS = {
  WAITING: 'لم تبدأ', IN_PROGRESS: 'قيد التنفيذ', IN_REVIEW: 'بانتظار العميل',
  APPROVED: 'تمت الموافقة', SKIPPED: 'من العميل', LATE: 'متأخر'
};
const chip = s => `<span class="chip ${s}">${STATUS[s] || s}</span>`;

/** Works out the order's current stage and overall state from its stages. */
function summarize(order, stages) {
  const current = stages.find(s => s.status !== 'APPROVED' && s.status !== 'SKIPPED');
  const done = stages.length > 0 && !current;
  let state = done ? 'APPROVED' : (current ? current.status : 'WAITING');
  if (!done && order.deadline && new Date(order.deadline) < new Date(new Date().toDateString())) state = 'LATE';
  return { current, done, state };
}

// ---------- page 1: dashboard ----------
async function dashboard() {
  view.innerHTML = `
    <div class="topbar">
      <div><h1>لوحة الطلبات</h1><p>كل طلباتك النشطة بمكان واحد</p></div>
      <a class="btn" href="#/new">+ طلب جديد</a>
    </div>
    <p class="muted">جاري التحميل…</p>`;

  const orders = await api('GET', '/api/orders');
  const rows = await Promise.all(orders.map(async o => {
    const stages = await api('GET', '/api/stages?orderId=' + o.id);
    return { o, stages, ...summarize(o, stages) };
  }));
  rows.sort((a, b) => b.o.id - a.o.id);

  const active = rows.filter(r => !r.done).length;
  const allStages = rows.flatMap(r => r.stages);
  const waitingClient = allStages.filter(s => s.status === 'IN_REVIEW').length;
  const waitingMe = allStages.filter(s => s.status === 'IN_PROGRESS').length;
  const late = rows.filter(r => r.state === 'LATE').length;

  // orders per service (donut)
  const counts = Object.keys(SERVICES).map(k => [k, rows.filter(r => r.o.serviceType === k).length]);
  const total = rows.length || 1;
  let acc = 0;
  const arcs = counts.map(([k, n]) => {
    const len = (n / total) * 100;
    const seg = `<circle r="15.9" cx="21" cy="21" fill="none" stroke="${SERVICES[k].color}" stroke-width="5"
                  stroke-dasharray="${len} ${100 - len}" stroke-dashoffset="${25 - acc}"></circle>`;
    acc += len;
    return n ? seg : '';
  }).join('');

  // latest activity, built from real data (created orders and approved stages)
  const events = [
    ...rows.map(r => ({ t: r.o.createdAt, c: 'var(--info)', text: `طلب جديد من ${r.o.clientName}`, sub: orderCode(r.o.id) })),
    ...allStages.filter(s => s.approvedAt).map(s => ({ t: s.approvedAt, c: 'var(--success)', text: `موافقة على مرحلة «${s.name}»`, sub: orderCode(s.orderId) }))
  ].sort((a, b) => new Date(b.t) - new Date(a.t)).slice(0, 5);

  view.innerHTML = `
    <div class="topbar">
      <div><h1>لوحة الطلبات</h1><p>كل طلباتك النشطة بمكان واحد</p></div>
      <div class="actions"><a class="btn secondary" href="#/link/${PROVIDER.slug}" target="_blank" rel="noopener">رابط الطلب للعملاء ↗</a><a class="btn" href="#/new">+ طلب جديد</a></div>
    </div>
    <div class="stats">
      <div class="card stat"><div class="label">طلبات نشطة</div><div class="value">${active}</div><div class="muted small">كل الطلبات المفتوحة</div></div>
      <div class="card stat"><div class="label">بانتظار العميل</div><div class="value">${waitingClient}</div><div class="muted small">مراحل بانتظار موافقة العميل</div></div>
      <div class="card stat"><div class="label">بانتظاري</div><div class="value">${waitingMe}</div><div class="muted small">مراحل بانتظار تسليمك</div></div>
      <div class="card stat late"><div class="label">متأخرة</div><div class="value">${late}</div><div class="muted small">تجاوزت موعد التسليم</div></div>
    </div>
    <div class="dash-body">
      <div class="card">
        <div class="table-head"><h2>الطلبات</h2><span class="muted small">${rows.length} طلب</span></div>
        ${rows.length ? `
        <div class="table-wrap"><table>
          <thead><tr><th>رقم الطلب</th><th>العميل</th><th>نوع الخدمة</th><th>المرحلة الحالية</th><th>التسليم</th><th>الحالة</th></tr></thead>
          <tbody>${rows.map(r => `
            <tr data-id="${r.o.id}">
              <td class="oid">${orderCode(r.o.id)}</td>
              <td>${esc(r.o.clientName)}</td>
              <td>${SERVICES[r.o.serviceType]?.name || esc(r.o.serviceType)}</td>
              <td>${r.current ? esc(r.current.name) : (r.done ? 'اكتمل' : '—')}</td>
              <td>${fmtDate(r.o.deadline)}</td>
              <td>${chip(r.state)}</td>
            </tr>`).join('')}
          </tbody></table></div>` : `<div class="empty">ما في طلبات لسا. <a href="#/new" class="oid">أنشئ أول طلب</a></div>`}
      </div>
      <div class="side">
        <div class="card">
          <h2>الطلبات حسب الخدمة</h2>
          <div class="donut-row">
            <svg viewBox="0 0 42 42" width="120" height="120" style="transform:rotate(-90deg)">
              <circle r="15.9" cx="21" cy="21" fill="none" stroke="var(--neutral-soft)" stroke-width="5"></circle>${arcs}
            </svg>
            <div class="legend">${counts.map(([k, n]) => `<span><i style="background:${SERVICES[k].color}"></i>${SERVICES[k].name} <b>${n}</b></span>`).join('')}</div>
          </div>
        </div>
        <div class="card">
          <h2>آخر النشاطات</h2>
          <div class="activity">${events.length ? events.map(e => `
            <div><i style="background:${e.c}"></i><span>${esc(e.text)}<br><span class="muted small">${e.sub} · ${fmtDate(e.t)}</span></span></div>`).join('')
            : '<span class="muted">لسا ما في نشاطات</span>'}</div>
        </div>
      </div>
    </div>`;

  view.querySelectorAll('tbody tr').forEach(tr => tr.addEventListener('click', () => (location.hash = '#/order/' + tr.dataset.id)));
}

// ---------- page 2: new order ----------
function newOrder() {
  const tomorrow = new Date(Date.now() + 86400000).toISOString().slice(0, 10);
  view.innerHTML = `
    <div class="topbar">
      <div><h1>طلب جديد</h1><p>العميل بيعبّي الطلب من رابط المزوّد، بدون ما يعمل حساب</p></div>
    </div>
    <div class="form-grid">
      <form class="card" id="orderForm" novalidate>
        <div class="section-title">بيانات العميل</div>
        <div class="row2">
          <div class="field"><label for="clientName">اسم العميل</label><input id="clientName" name="clientName" required placeholder="خالد العتيبي"></div>
          <div class="field"><label for="clientContact">رقم واتساب أو بريد إلكتروني</label><input id="clientContact" name="clientContact" required placeholder="+966 50 000 0000" dir="ltr"></div>
        </div>

        <div class="section-title">نوع الخدمة</div>
        <div class="services">
          ${Object.entries(SERVICES).map(([k, s], i) => `
            <label class="service"><input type="radio" name="serviceType" value="${k}" ${i === 0 ? 'checked' : ''}><b>${s.name}</b><small>${k}</small></label>`).join('')}
        </div>
        <div class="row2">
          <div class="field"><label for="startStage">تبدأ من مرحلة</label><select id="startStage" name="startStage"></select></div>
          <div class="field"><label for="deadline">موعد التسليم</label><input id="deadline" name="deadline" type="date" min="${tomorrow}" required></div>
        </div>

        <div class="section-title">الـ Brief</div>
        <div class="field"><label for="purpose">الهدف من الفيديو</label><input id="purpose" name="purpose" required placeholder="فيديو تعريفي مدته 60 ثانية لمشروع سكني جديد"></div>
        <div class="row2">
          <div class="field"><label for="targetAudience">الجمهور المستهدف</label><input id="targetAudience" name="targetAudience" placeholder="العائلات في الرياض"></div>
          <div class="field"><label for="durationSeconds">المدة (بالثواني)</label><input id="durationSeconds" name="durationSeconds" type="number" min="1" placeholder="60"></div>
        </div>
        <div class="field"><label for="referenceLinks">روابط فيديوهات مرجعية</label><input id="referenceLinks" name="referenceLinks" dir="ltr" placeholder="https://youtu.be/…"></div>
        <div class="field"><label for="focusPoints">نقاط التركيز</label><textarea id="focusPoints" name="focusPoints" placeholder="تعليق صوتي باللهجة السعودية · إظهار الشعار بأول 3 ثواني"></textarea></div>

        <div class="actions" style="justify-content:flex-start">
          <button class="btn" type="submit" id="submitBtn">إرسال الطلب</button>
          <a class="btn secondary" href="#/">إلغاء</a>
        </div>
      </form>

      <div class="card">
        <h2 id="stepsTitle">المراحل</h2>
        <p class="muted small">بعد الإرسال بتنشأ مراحل الطلب من قالب الخدمة، وكل مرحلة بتستنى موافقة العميل قبل اللي بعدها.</p>
        <ul class="steps" id="steps"></ul>
        <div class="note">كل مرحلة فيها جولات تعديل مشمولات (العدد من Config Server). أي جولة إضافية بتحتاج موافقة المزوّد.</div>
      </div>
    </div>`;

  const form = document.getElementById('orderForm');
  const startSel = document.getElementById('startStage');
  const service = () => form.serviceType.value;

  function refreshStages() {
    const list = SERVICES[service()].stages;
    const prev = startSel.value;
    startSel.innerHTML = list.map((s, i) => `<option value="${esc(s)}">${esc(s)}${i === 0 ? ' (من الصفر)' : ''}</option>`).join('');
    if (list.includes(prev)) startSel.value = prev;
    const start = list.indexOf(startSel.value);
    document.getElementById('stepsTitle').textContent = 'مراحل ' + SERVICES[service()].name;
    document.getElementById('steps').innerHTML = list.map((s, i) =>
      `<li class="${i < start ? 'skipped' : i === start ? 'start' : ''}"><span>${i + 1}</span>${esc(s)}</li>`).join('');
  }
  form.addEventListener('change', refreshStages);
  refreshStages();

  form.addEventListener('submit', async e => {
    e.preventDefault();
    const f = Object.fromEntries(new FormData(form));
    if (!f.clientName || !f.clientContact || !f.purpose || !f.deadline) {
      toast('عبّي الحقول المطلوبة: الاسم، التواصل، الهدف، وموعد التسليم', true);
      return;
    }
    const btn = document.getElementById('submitBtn');
    btn.disabled = true;
    try {
      // 1) Create the order in the Order Service
      const order = await api('POST', '/api/orders', {
        clientName: f.clientName, clientContact: f.clientContact, serviceType: f.serviceType,
        startStage: f.startStage, purpose: f.purpose, targetAudience: f.targetAudience || null,
        durationSeconds: f.durationSeconds ? Number(f.durationSeconds) : null,
        referenceLinks: f.referenceLinks || null, focusPoints: f.focusPoints || null, deadline: f.deadline
      });
      // 2) Create its stages in the Stage Service (from the chosen start stage)
      const list = SERVICES[f.serviceType].stages;
      const from = list.indexOf(f.startStage);
      const created = [];
      for (let i = from; i < list.length; i++) {
        created.push(await api('POST', '/api/stages', { orderId: order.id, name: list[i], sequenceNo: i + 1 }));
      }
      // 3) The first stage starts immediately
      if (created[0]) await api('PUT', `/api/stages/${created[0].id}/status`, { status: 'IN_PROGRESS' });
      toast(`تم إنشاء الطلب ${orderCode(order.id)} مع ${created.length} مراحل`);
      location.hash = '#/order/' + order.id;
    } catch (err) {
      toast('ما زبط إنشاء الطلب: ' + err.message, true);
      btn.disabled = false;
    }
  });
}

// ---------- page 3: order + stages ----------
async function orderPage(id) {
  view.innerHTML = '<p class="muted">جاري التحميل…</p>';
  let order;
  try {
    order = await api('GET', '/api/orders/' + id);
  } catch (err) {
    view.innerHTML = `<div class="card empty">ما لقينا الطلب. ${esc(err.message)}<br><br><a class="btn" href="#/">رجوع للوحة</a></div>`;
    return;
  }
  const stages = await api('GET', '/api/stages?orderId=' + id);
  const { state } = summarize(order, stages);
  const svc = SERVICES[order.serviceType] || { name: order.serviceType };

  const actionButtons = s => {
    if (s.status === 'IN_PROGRESS') return `<input class="preview-in" id="preview-${s.id}" dir="ltr" placeholder="رابط النسخة (Drive / Vimeo)" value="${esc(s.previewUrl || '')}">
      <button class="btn sm" data-act="IN_REVIEW" data-id="${s.id}">رفع نسخة للمراجعة</button>`;
    if (s.status === 'IN_REVIEW') return `
      <button class="btn sm success" data-act="APPROVED" data-id="${s.id}">موافقة ✓</button>
      <button class="btn sm danger" data-act="IN_PROGRESS" data-id="${s.id}">طلب تعديل</button>`;
    return '';
  };

  view.innerHTML = `
    <div class="topbar">
      <div><h1>طلب ${orderCode(order.id)} · ${esc(order.clientName)}</h1>
        <p>${svc.name} · بدأ من «${esc(order.startStage || '—')}» · التسليم ${fmtDate(order.deadline)}</p></div>
      <div class="actions">${chip(state)}<a class="btn secondary" href="#/track/${esc(order.trackingToken)}" target="_blank" rel="noopener">صفحة العميل ↗</a><a class="btn secondary" href="#/">رجوع للوحة</a></div>
    </div>
    <div class="order-grid">
      <div class="card">
        <div class="table-head"><h2>مراحل الطلب</h2><span class="muted small">من Stage Service</span></div>
        ${stages.length ? stages.map(s => {
          const left = s.includedRounds - s.usedRounds;
          return `
          <div class="stage ${s.status}">
            <span class="num">${s.sequenceNo}</span>
            <div class="info"><b>${esc(s.name)}</b><span class="muted small">${s.approvedAt ? 'وافق ' + fmtDate(s.approvedAt) : (s.status === 'IN_REVIEW' ? 'نسخة جاهزة للمراجعة' : '—')}</span>
              ${s.previewUrl && s.status !== 'WAITING' ? `<a class="small link" href="${esc(s.previewUrl)}" target="_blank" rel="noopener noreferrer">النسخة المرسلة ↗</a>` : ''}
              ${s.revisionNote && s.status === 'IN_PROGRESS' ? `<span class="rev-note">ملاحظة العميل: ${esc(s.revisionNote)}</span>` : ''}</div>
            ${chip(s.status)}
            <div class="btns">${actionButtons(s)}</div>
            <div class="rounds">الجولات المتبقية<b dir="ltr">${left} / ${s.includedRounds}</b></div>
          </div>`;
        }).join('') : '<div class="empty">لسا ما في مراحل لهذا الطلب</div>'}

        <form class="add-stage" id="addStage" novalidate>
          <div class="field"><label for="stageName">اسم مرحلة جديدة</label><input id="stageName" required placeholder="مثال: الموسيقى والمؤثرات"></div>
          <div class="field"><label for="stageSeq">الترتيب</label><input id="stageSeq" type="number" min="1" value="${stages.length + 1}"></div>
          <button class="btn" type="submit">+ إضافة</button>
        </form>
        <p class="api-hint">POST /api/stages → Stage Service → GET /api/orders/${order.id} (Order Service)</p>
      </div>

      <div class="side-col">
      <div class="card ai-card" id="aiCard"><p class="muted small">جاري تحميل مهمة المونتاج…</p></div>
      <div class="card brief">
        <h2>الـ Brief</h2>
        <dl>
          <dt>الهدف</dt><dd>${esc(order.purpose)}</dd>
          <dt>الجمهور</dt><dd>${esc(order.targetAudience || '—')}</dd>
          <dt>المدة</dt><dd>${order.durationSeconds ? order.durationSeconds + ' ثانية' : '—'}</dd>
          <dt>نقاط التركيز</dt><dd>${esc(order.focusPoints || '—')}</dd>
          <dt>مراجع</dt><dd dir="ltr" style="text-align:right">${esc(order.referenceLinks || '—')}</dd>
          <dt>التواصل</dt><dd dir="ltr" style="text-align:right">${esc(order.clientContact)}</dd>
        </dl>
        <p class="muted small" style="margin-bottom:0">من Order Service</p>
      </div>
      </div>
    </div>`;
  aiCard(id);

  // stage buttons: review / approve / revision
  view.querySelectorAll('[data-act]').forEach(b => b.addEventListener('click', async () => {
    b.disabled = true;
    try {
      const body = { status: b.dataset.act };
      if (b.dataset.act === 'IN_REVIEW') {
        const url = document.getElementById('preview-' + b.dataset.id).value.trim();
        if (!/^https?:\/\/./.test(url)) { toast('حط رابط النسخة (يبدأ بـ https://) عشان العميل يشوفها', true); b.disabled = false; return; }
        body.previewUrl = url;
      }
      const updated = await api('PUT', `/api/stages/${b.dataset.id}/status`, body);
      if (b.dataset.act === 'APPROVED') {
        // open the next waiting stage automatically
        const next = stages.find(s => s.sequenceNo > updated.sequenceNo && s.status === 'WAITING');
        if (next) await api('PUT', `/api/stages/${next.id}/status`, { status: 'IN_PROGRESS' });
        toast(`تمت الموافقة على «${updated.name}»` + (next ? ` وبدأت «${next.name}»` : ' — هاي آخر مرحلة'));
      } else if (b.dataset.act === 'IN_PROGRESS') {
        toast(`طلب تعديل على «${updated.name}» — ضايل ${updated.includedRounds - updated.usedRounds} جولة`);
      } else {
        toast(`«${updated.name}» صارت بانتظار مراجعة العميل`);
      }
    } catch (err) {
      toast(err.message, true);
    }
    orderPage(id);
  }));

  // add a stage
  document.getElementById('addStage').addEventListener('submit', async e => {
    e.preventDefault();
    const name = document.getElementById('stageName').value.trim();
    const seq = Number(document.getElementById('stageSeq').value);
    if (!name) { toast('اكتب اسم المرحلة', true); return; }
    try {
      await api('POST', '/api/stages', { orderId: Number(id), name, sequenceNo: seq });
      toast(`انضافت مرحلة «${name}»`);
      orderPage(id);
    } catch (err) {
      toast('ما زبط: ' + err.message, true);
    }
  });
}


// =====================================================================
//  CLIENT SIDE (what the customer sees, on his phone). Opened from a link, no account:
//    #/link/yousef      -> the provider's order link: 3 short steps
//    #/track/{token}    -> the client follows the order and approves stages.
//                          {token} is the order's random trackingToken, not its id.
// =====================================================================
const PROVIDER = { slug: 'yousef', name: 'يوسف', title: 'مونتير ومصمم موشن' };
const SERVICE_ICON = { MOTION_GRAPHICS: 'clapperboard', VIDEO_EDITING: 'film', AI_PRODUCT_VIDEO: 'wand-sparkles' };
const SERVICE_INFO = {
  MOTION_GRAPHICS: 'فيديو أنيميشن من الفكرة للتسليم',
  VIDEO_EDITING: 'عندك تصوير جاهز؟ ابعته وبنمنتجه',
  AI_PRODUCT_VIDEO: 'فيديوهات قصيرة لمنتجاتك بالذكاء الاصطناعي'
};
const DURATIONS = [15, 30, 60, 90];
const trackLink = token => location.origin + location.pathname + '#/track/' + token;
const firstName = n => esc(String(n || '').trim().split(/\s+/)[0]);

/** Wraps a client screen. */
function clientShell(inner) {
  view.innerHTML = `<div class="cl">${inner}<footer class="cl-foot">مونتاج · كل طلباتك وموافقاتك بمكان واحد</footer></div>`;
}

/** A field card: icon tile + label + input. */
const fieldCard = (ic, label, input, extra = '') =>
  `<label class="cl-card cl-f"><span class="cl-tile">${icon(ic)}</span><span class="cl-in"><span>${label}</span>${input}</span>${extra}</label>`;

// ---------- client page 1: order link (3 short steps) ----------
function clientOrder() {
  const data = { serviceType: 'MOTION_GRAPHICS', durationSeconds: '60', answers: {}, files: {}, links: {}, references: [] };
  let step = 0, templates = null;
  const tomorrow = new Date(Date.now() + 86400000).toISOString().slice(0, 10);
  // video editing gets the AI montage steps (template, its questions + footage, liked references)
  const steps = () => data.serviceType === 'VIDEO_EDITING'
    ? ['service', 'template', 'brief', 'refs', 'you']
    : data.serviceType === 'AI_PRODUCT_VIDEO'
      ? ['service', 'aiRef', 'brief', 'you']   // AI video: built from an analysed reference video
      : ['service', 'details', 'you'];
  const TITLES = { aiRef: 'الفيديو المرجعي', details: 'تفاصيل الفيديو', template: 'أسلوب الفيديو', brief: 'تفاصيل الفيديو', refs: 'مراجع أعجبتك', you: 'بياناتك' };
  const tpl = () => (templates || []).find(t => t.id === Number(data.templateId));
  const linksOf = g => (data.links[g] || '').split(/\s+/).filter(Boolean);
  const footageList = () => (tpl() ? tpl().footageGroups : []).flatMap(g =>
    [...(data.files[g] || []), ...linksOf(g)].map(ref => ({ group: g, ref })));

  async function loadTemplates() {
    if (templates) return;
    try { templates = (await api('GET', '/api/templates')).sort((x, y) => (x.genre === 'CUSTOM') - (y.genre === 'CUSTOM') || x.id - y.id); }
    catch (err) { templates = []; toast('خدمة القوالب مش متاحة هلأ: ' + err.message, true); }
  }

  function render() {
    const list = steps(), kind = list[step], n = list.length;
    const svc = SERVICES[data.serviceType];
    const top = step === 0
      ? `<div class="cl-top"><span class="cl-avatar">${PROVIDER.name[0]}</span>
           <div class="cl-who"><b>${PROVIDER.name}</b><small>${PROVIDER.title} · عبر مونتاج</small></div>
           <span class="cl-pill">1 من ${n}</span></div>`
      : `<div class="cl-top"><button class="cl-rbtn" type="button" id="back" aria-label="رجوع">${icon('arrow-right')}</button>
           <div class="cl-ttl">${TITLES[kind]}</div><span class="cl-pill">${step + 1} من ${n}</span></div>
         <div class="cl-bar">${list.map((_, i) => `<i class="${i <= step ? 'on' : ''}"></i>`).join('')}</div>`;
    const custom = data.customDuration || (data.durationSeconds && !DURATIONS.includes(Number(data.durationSeconds)));
    const t = tpl();

    let body = '';
    if (kind === 'service') body = `
        <div class="cl-hero"><h1>أهلًا، شو بدك نعمللك؟</h1><p>طلبك بـ ${n} خطوات قصيرة وبدون ما تعمل حساب</p></div>
        <div class="cl-orbs" role="radiogroup" aria-label="الخدمة">${Object.entries(SERVICES).map(([k, s]) => `
          <label class="cl-orb ${data.serviceType === k ? 'on' : ''}"><input type="radio" name="serviceType" value="${k}" ${data.serviceType === k ? 'checked' : ''}>
            <i>${icon(SERVICE_ICON[k])}</i>${s.name}</label>`).join('')}
        </div>
        <div class="cl-card">
          <div class="cl-svc"><span class="cl-tile amber">${icon(SERVICE_ICON[data.serviceType])}</span>
            <div><b>${svc.name}</b><div class="cl-muted sm">${SERVICE_INFO[data.serviceType]} · ${svc.stages.length} مراحل</div></div></div>
          <span class="cl-lbl">من وين بدك تبدأ؟</span>
          <div class="cl-chips">${svc.stages.slice(0, -1).map((s, i) => `
            <label class="cl-chip ${(data.startStage || svc.stages[0]) === s ? 'on' : ''}"><input type="radio" name="startStage" value="${esc(s)}" ${(data.startStage || svc.stages[0]) === s ? 'checked' : ''}>${i === 0 ? 'من الصفر' : esc(s)}</label>`).join('')}
          </div>
          <p class="cl-muted sm" style="margin-top:10px">${data.serviceType === 'VIDEO_EDITING'
            ? 'بالمونتاج بتختار قالب مأخوذ من فيديو مرجعي، والذكاء الاصطناعي بينفّذ على أسلوبه.'
            : data.serviceType === 'AI_PRODUCT_VIDEO'
              ? 'بتبعتلنا فيديو عجبك، بنحلله لقطة لقطة، وبنولّد فيديو منتجك على نفس أسلوبه.'
              : 'إذا عندك إشي جاهز (سكربت مثلًا)، اختار المرحلة اللي بعده.'}</p>
        </div>`;
    else if (kind === 'template') body = `
        <div class="cl-hero sm"><h1>اختار أسلوب الفيديو</h1><p>كل قالب مأخوذ من فيديو مرجعي، وفيه طريقة المونتاج والأسئلة اللي بنحتاجها منك.</p></div>
        ${templates === null ? '<div class="cl-card"><p class="cl-muted">جاري تحميل القوالب…</p></div>'
          : !templates.length ? '<div class="cl-card"><p class="cl-muted">ما في قوالب متاحة هلأ.</p></div>'
          : templates.filter(x => x.genre !== 'AI_VIDEO').map(x => `
          <label class="cl-card cl-tpl ${x.genre === 'CUSTOM' ? 'custom' : ''} ${Number(data.templateId) === x.id ? 'on' : ''}">
            <input type="radio" name="templateId" value="${x.id}" ${Number(data.templateId) === x.id ? 'checked' : ''}>
            <span class="cl-thumb">${icon(x.genre === 'CUSTOM' ? 'link' : 'play')}<small>${x.genre === 'CUSTOM' ? '' : esc(x.aspectRatio || '')}</small></span>
            <span class="cl-tpl-in"><b>${esc(x.nameAr || x.name)}</b>
              ${x.genre === 'CUSTOM'
                ? '<small>ابعت فيديو عجبك، وبنحلله فريم فريم وبنمنتج لقطاتك على نفس أسلوبه</small>'
                : `<small>${GENRE_AR[x.genre] || x.genre} · ${fmtDur(x.targetDurationSeconds)}</small>
              <em>${x.sections.length} مقاطع · ${x.questions.length} أسئلة</em>`}</span>
            ${Number(data.templateId) === x.id ? `<span class="cl-tick">${icon('check')}</span>` : ''}
          </label>`).join('')}`;
    else if (kind === 'aiRef') body = `
        <div class="cl-hero sm"><h1>ابعتلنا فيديو عجبك</h1><p>بنحلله لقطة لقطة: حركة الكاميرا، الإضاءة، الإيقاع، والكتابة. وبعدها بنولّد فيديو منتجك على نفس الأسلوب.</p></div>
        <div class="cl-card cl-q ${data.missingRef ? 'err' : ''}"><span class="cl-lbl">رابط الفيديو المرجعي *</span>
          <input class="cl-input" name="primaryUrl" dir="ltr" value="${esc(data.primaryUrl || '')}" placeholder="https://www.instagram.com/reel/…">
          <span class="cl-lbl" style="margin-top:12px">شو عجبك فيه؟ *</span>
          <input class="cl-input" name="primaryLiked" value="${esc(data.primaryLiked || '')}" placeholder="مثال: حركة الكاميرا البطيئة حول المنتج">
          ${data.missingRef ? '<span class="cl-err">الرابط وشو عجبك إجباريين</span>' : ''}</div>
        <div class="cl-card cl-we"><span class="cl-tag purple">${icon('sparkles')} هاد علينا إحنا</span>
          <ul><li>بنحلل الفيديو لقطة لقطة</li><li>بنكتب وصف لكل لقطة</li><li>بنولّد اللقطات بصور منتجك الحقيقية</li></ul></div>`;
    else if (kind === 'brief') body = `
        <div class="cl-note">${icon('layers')}<span>قالب: <b>${esc(t ? (t.nameAr || t.name) : '—')}</b> · بنسألك بس عن اللي بتعرفه، والباقي علينا.</span></div>
        ${fieldCard('target', 'شو الهدف من الفيديو؟ *', `<input name="purpose" value="${esc(data.purpose)}" placeholder="${data.serviceType === 'AI_PRODUCT_VIDEO' ? 'مثال: إعلان لمنتج جديد على إنستغرام' : 'مثال: توثيق توزيع طرود غذائية للمتبرعين'}">`)}
        ${t && t.genre === 'CUSTOM' ? `
          <div class="cl-card cl-q ${data.missingRef ? 'err' : ''}"><span class="cl-lbl">رابط الفيديو المرجعي اللي عجبك *</span>
            <input class="cl-input" name="primaryUrl" dir="ltr" value="${esc(data.primaryUrl || '')}" placeholder="https://www.instagram.com/reel/…">
            <span class="cl-lbl" style="margin-top:12px">شو عجبك فيه؟ *</span>
            <input class="cl-input" name="primaryLiked" value="${esc(data.primaryLiked || '')}" placeholder="مثال: طريقة دخول الكتابة والانتقالات السريعة">
            ${data.missingRef ? '<span class="cl-err">الرابط وشو عجبك إجباريين</span>' : ''}</div>` : ''}
        ${(t ? t.questions : []).map((q, i) => `
          <label class="cl-card cl-q ${data.missing?.includes(q) ? 'err' : ''}"><span class="cl-lbl">${esc(qAr(q))} *</span>
            <input class="cl-input" name="q${i}" value="${esc(data.answers[q] || '')}" placeholder="اكتب جوابك">
            ${data.missing?.includes(q) ? '<span class="cl-err">هذا السؤال إجباري</span>' : ''}</label>`).join('')}
        <span class="cl-lbl cl-sec">المواد: كل نوع بمجلده *</span>
        ${(t ? t.footageGroups : []).map((g, gi) => `
        <div class="cl-card cl-up">
          <div class="cl-grp"><b>${esc(groupAr(g))}</b>${(data.files[g] || []).length + linksOf(g).length ? `<span>${(data.files[g] || []).length + linksOf(g).length} ملفات</span>` : ''}</div>
          <label class="cl-drop sm">${icon('upload')}<b>اختار الملفات</b><input type="file" class="gfiles" data-g="${gi}" multiple accept="video/*,image/*,audio/*"></label>
          <textarea class="cl-input" name="links${gi}" rows="1" dir="ltr" placeholder="أو روابط Drive">${esc(data.links[g] || '')}</textarea>
          ${(data.files[g] || []).length ? `<div class="cl-files">${data.files[g].map(f => `<span>${icon('film')}${esc(f)}</span>`).join('')}</div>` : ''}
        </div>`).join('')}
        ${t && t.preparationTasks.length ? `<div class="cl-card cl-we"><span class="cl-tag purple">${icon('sparkles')} هاد علينا إحنا</span>
          <ul>${t.preparationTasks.map(p => `<li>${esc(taskAr(p))}</li>`).join('')}</ul></div>` : ''}`;
    else if (kind === 'refs') body = `
        <div class="cl-hero sm"><h1>عندك فيديو عجبك جزء منه؟</h1><p>حط الرابط، اختار القسم، واكتب شو بالضبط عجبك. الذكاء الاصطناعي بيقلّد هذا الجزء بس. (اختياري)</p></div>
        ${data.references.map((r, i) => `
          <div class="cl-card cl-ref"><span class="cl-ref-sec">${esc(secAr(r.section))}</span>
            <a dir="ltr" href="${esc(r.url)}" target="_blank" rel="noopener noreferrer">${esc(r.url.replace(/^https?:\/\//, '').slice(0, 42))}</a>
            <p>«${esc(r.likedAspect)}»</p><button type="button" class="cl-x" data-del="${i}" aria-label="حذف">${icon('x')}</button></div>`).join('')}
        <div class="cl-card">
          <span class="cl-lbl">رابط الفيديو</span><input class="cl-input" id="refUrl" dir="ltr" value="${esc(data.refUrlDraft || '')}" placeholder="https://youtu.be/…">
          ${t && t.genre === 'CUSTOM' ? '' : `<span class="cl-lbl">لأي قسم؟</span>`}
          <div class="cl-chips">${(t && t.genre !== 'CUSTOM' ? t.sections : []).map(s => s.split(':')[0]).map(s => `<label class="cl-chip ${data.refSection === s ? 'on' : ''}"><input type="radio" name="refSection" value="${esc(s)}" ${data.refSection === s ? 'checked' : ''}>${esc(SECTION_AR[s] || s)}</label>`).join('')}</div>
          <span class="cl-lbl">شو عجبك فيه بالضبط؟</span><input class="cl-input" id="refLiked" value="${esc(data.refLikedDraft || '')}" placeholder="مثال: طريقة عدّ الطرود على الشاشة">
          <button type="button" class="cl-add" id="addRef">+ أضف المرجع</button>
        </div>`;
    else if (kind === 'details') body = `
        ${fieldCard('target', 'شو الهدف من الفيديو؟ *', `<input name="purpose" value="${esc(data.purpose)}" placeholder="مثال: فيديو تعريفي لمشروعنا الجديد">`)}
        ${fieldCard('users', 'مين جمهورك؟', `<input name="targetAudience" value="${esc(data.targetAudience)}" placeholder="العائلات في الرياض">`)}
        <div class="cl-card">
          <div class="cl-f flat"><span class="cl-tile">${icon('clock')}</span><span class="cl-in"><span>مدة الفيديو</span><b>${data.durationSeconds ? data.durationSeconds + ' ثانية' : 'مش محددة'}</b></span></div>
          <div class="cl-seg">${DURATIONS.map(d => `<label class="${Number(data.durationSeconds) === d ? 'on' : ''}"><input type="radio" name="durationSeconds" value="${d}" ${Number(data.durationSeconds) === d ? 'checked' : ''}>${d}ث</label>`).join('')}
            <label class="${custom ? 'on' : ''}"><input type="radio" name="durationMode" value="custom" ${custom ? 'checked' : ''}>غير</label></div>
          ${custom ? `<input class="cl-input" name="durationSeconds" type="number" min="1" value="${esc(data.durationSeconds)}" placeholder="المدة بالثواني">` : ''}
        </div>
        ${fieldCard('link', 'فيديوهات عجبتك (روابط)', `<input name="referenceLinks" dir="ltr" value="${esc(data.referenceLinks)}" placeholder="https://youtu.be/…">`)}
        ${fieldCard('pencil-line', 'نقاط ما بدك ننساها', `<textarea name="focusPoints" rows="2" placeholder="لهجة سعودية · الشعار بأول 3 ثواني">${esc(data.focusPoints)}</textarea>`)}`;
    else body = `
        ${fieldCard('user', 'اسمك *', `<input name="clientName" value="${esc(data.clientName)}" placeholder="رنا – مؤسسة إغاثية" autocomplete="name">`)}
        ${fieldCard('message-circle', 'واتساب أو إيميل (عشان نبلغك) *', `<input name="clientContact" dir="ltr" value="${esc(data.clientContact)}" placeholder="+970 59 000 0000">`)}
        ${fieldCard('calendar-days', 'متى بدك الفيديو؟ *', `<input name="deadline" type="date" min="${tomorrow}" value="${esc(data.deadline)}">`)}
        <div class="cl-note">${icon('layers')}<span>كل مرحلة بتوصلك للمراجعة، وما بنكمل للي بعدها إلا بموافقتك. وإلك جولتين تعديل بكل مرحلة.</span></div>`;

    const last = step === n - 1;
    clientShell(`${top}
      <form id="cform" class="cl-form" novalidate>${body}
        <button class="cl-cta ${last ? 'full' : ''}" type="submit" id="next"><span>${last ? 'أرسل الطلب' : kind === 'refs' && !data.references.length ? 'تخطّي' : 'التالي'}</span>${last ? '' : `<span class="go">${icon('arrow-left')}</span>`}</button>
      </form>`);

    const form = document.getElementById('cform');
    const save = () => {
      const ru = document.getElementById('refUrl'), rl = document.getElementById('refLiked');
      if (ru) { data.refUrlDraft = ru.value; data.refLikedDraft = rl.value; }
      const fd = new FormData(form);
      for (const [k, v] of fd) {
        if (k === 'durationMode') continue;
        if (/^q\d+$/.test(k)) { data.answers[t.questions[Number(k.slice(1))]] = v.trim(); continue; }
        if (/^links\d+$/.test(k)) { data.links[t.footageGroups[Number(k.slice(5))]] = v; continue; }
        data[k] = v;
      }
    };
    form.addEventListener('change', e => {
      if (e.target.name === 'durationMode') { save(); data.durationSeconds = ''; data.customDuration = true; render(); form.querySelector('[name=durationSeconds][type=number]')?.focus(); return; }
      if (e.target.classList.contains('gfiles')) { save(); const g = t.footageGroups[Number(e.target.dataset.g)]; data.files[g] = [...(data.files[g] || []), ...[...e.target.files].map(f => f.name)]; render(); return; }
      save();
      if (e.target.name === 'serviceType') data.startStage = undefined;
      if (e.target.name === 'templateId') { data.answers = {}; data.references = []; data.files = {}; data.links = {}; }
      if (e.target.name === 'durationSeconds' && e.target.type === 'radio') data.customDuration = false;
      if (e.target.type === 'radio') render();
    });
    document.getElementById('back')?.addEventListener('click', () => { save(); step--; render(); });
    document.getElementById('addRef')?.addEventListener('click', () => {
      save();
      const url = document.getElementById('refUrl').value.trim(), liked = document.getElementById('refLiked').value.trim();
      if (!/^https?:\/\/./.test(url)) return toast('حط رابط الفيديو (يبدأ بـ https://)', true);
      if (!liked) return toast('اكتب شو عجبك فيه بالضبط', true);
      data.references.push({ url, section: data.refSection || null, likedAspect: liked });
      data.refSection = data.refUrlDraft = data.refLikedDraft = undefined; render();
    });
    view.querySelectorAll('[data-del]').forEach(b => b.addEventListener('click', () => { data.references.splice(Number(b.dataset.del), 1); render(); }));

    form.addEventListener('submit', async e => {
      e.preventDefault();
      save();
      if (kind === 'service') {
        data.startStage = data.startStage || SERVICES[data.serviceType].stages[0];
        if (data.serviceType === 'VIDEO_EDITING') { step = 1; render(); await loadTemplates(); return render(); }
        if (data.serviceType === 'AI_PRODUCT_VIDEO') {
          await loadTemplates();
          const ai = (templates || []).find(x => x.genre === 'AI_VIDEO');
          if (!ai) return toast('خدمة فيديو الذكاء الاصطناعي مش متاحة هلأ', true);
          data.templateId = ai.id; step = 1; return render();
        }
        step = 1; return render();
      }
      if (kind === 'template') { if (!tpl()) return toast('اختار قالب', true); step++; return render(); }
      if (kind === 'aiRef') {
        data.missingRef = !/^https?:\/\/./.test(data.primaryUrl || '') || !(data.primaryLiked || '').trim();
        if (data.missingRef) { render(); return toast('حط رابط الفيديو المرجعي وشو عجبك فيه', true); }
        step++; return render();
      }
      if (kind === 'brief') {
        if (!data.purpose) return toast('اكتب الهدف من الفيديو', true);
        data.missing = t.questions.filter(q => !data.answers[q]);
        if (data.missing.length) { render(); return toast(`في ${data.missing.length} أسئلة ناقصة`, true); }
        if (t.genre === 'CUSTOM') {
          data.missingRef = !/^https?:\/\/./.test(data.primaryUrl || '') || !(data.primaryLiked || '').trim();
          if (data.missingRef) { render(); return toast('حط رابط الفيديو المرجعي وشو عجبك فيه', true); }
        }
        if (!footageList().length) return toast('ارفع المواد أو حط روابطها', true);
        step++; return render();
      }
      if (kind === 'details') { if (!data.purpose) return toast('اكتب الهدف من الفيديو', true); step++; return render(); }
      if (kind === 'refs') { step++; return render(); }
      if (!data.clientName || !data.clientContact || !data.deadline) return toast('عبّي اسمك وطريقة التواصل والموعد', true);
      const btn = document.getElementById('next'); btn.disabled = true;
      try {
        const order = await api('POST', '/api/orders', {
          clientName: data.clientName, clientContact: data.clientContact, serviceType: data.serviceType,
          startStage: data.startStage, purpose: data.purpose, targetAudience: data.targetAudience || null,
          durationSeconds: data.durationSeconds && data.serviceType !== 'VIDEO_EDITING' ? Number(data.durationSeconds) : null,
          referenceLinks: data.referenceLinks || null, focusPoints: data.focusPoints || null, deadline: data.deadline
        });
        // create the stages from the chosen start stage, then start the first one
        const list = SERVICES[data.serviceType].stages;
        // with an AI montage the footage is already uploaded here, so "receiving materials" is done
        if (data.serviceType === 'VIDEO_EDITING' && tpl() && data.startStage === list[0]) data.startStage = list[1];
        const from = list.indexOf(data.startStage);
        let first;
        for (let i = from; i < list.length; i++) {
          const st = await api('POST', '/api/stages', { orderId: order.id, name: list[i], sequenceNo: i + 1 });
          first = first || st;
        }
        if (first) await api('PUT', `/api/stages/${first.id}/status`, { status: 'IN_PROGRESS' });
        // AI montage: one edit job per order (AI Montage Service checks the order through REST)
        let job = null;
        if ((data.serviceType === 'VIDEO_EDITING' || data.serviceType === 'AI_PRODUCT_VIDEO') && tpl()) {
          job = await api('POST', '/api/edit-jobs', {
            orderId: order.id, templateId: tpl().id, answers: data.answers, footage: footageList(), references: data.references,
            primaryReference: ['CUSTOM', 'AI_VIDEO'].includes(tpl().genre) ? { url: data.primaryUrl, likedAspect: data.primaryLiked } : null });
        }
        const link = trackLink(order.trackingToken);
        clientShell(`
          <div class="cl-done">
            <div class="cl-ring"><i>${icon('check')}</i></div>
            <h1>وصل طلبك يا ${firstName(data.clientName)}!</h1>
            <p class="cl-muted sm">رقم طلبك</p>
            <div class="cl-bigid">${orderCode(order.id)}</div>
            <p class="cl-muted">${job ? (tpl().genre === 'AI_VIDEO' ? 'جهزنا مواصفات الفيديو من الفيديو المرجعي اللي بعتّه، و' : `جهزنا مواصفات المونتاج على قالب «${esc(tpl().nameAr || tpl().name)}»، و`) : ''}${PROVIDER.name} بلّش يشتغل على مرحلة «${esc(data.startStage)}». احفظ الرابط، منه بتتابع وبتوافق على كل مرحلة.</p>
            <div class="cl-copy"><code>${esc(link)}</code><button class="cl-rbtn amber" type="button" id="copy" aria-label="نسخ الرابط">${icon('copy')}</button></div>
          </div>
          <a class="cl-cta" href="#/track/${esc(order.trackingToken)}"><span>تابع طلبي</span><span class="go">${icon('arrow-left')}</span></a>`);
        document.getElementById('copy').addEventListener('click', e => copyText(link, e.currentTarget));
      } catch (err) { toast('ما زبط إرسال الطلب: ' + err.message, true); btn.disabled = false; }
    });
  }
  render();
}

async function copyText(text, btn) {
  try { await navigator.clipboard.writeText(text); btn.innerHTML = icon('check'); toast('انسخ الرابط ✓'); }
  catch { toast('انسخ الرابط يدويًا: ' + text); }
}

// ---------- client page 2: track my order ----------
async function clientTrack(token) {
  clientShell('<div class="cl-card"><p class="cl-muted">جاري التحميل…</p></div>');
  let order;
  try { order = await api('GET', '/api/orders/track/' + encodeURIComponent(token)); }
  catch { clientShell('<div class="cl-done"><h1>ما لقينا الطلب</h1><p class="cl-muted">تأكد من الرابط اللي وصلك.</p></div>'); return; }
  const stages = await api('GET', '/api/stages?orderId=' + order.id);
  const done = stages.filter(s => s.status === 'APPROVED').length;
  const pct = stages.length ? Math.round(done / stages.length * 100) : 0;
  const cur = stages.find(s => s.status !== 'APPROVED' && s.status !== 'SKIPPED');
  const svc = SERVICES[order.serviceType] || { name: order.serviceType };
  const left = cur ? cur.includedRounds - cur.usedRounds : 0;

  let turn = '';
  if (!cur) turn = `<div class="cl-card cl-turn ok"><span class="cl-tag">${icon('check')} خلصنا</span>
      <h3>كل المراحل موافق عليها</h3><p class="cl-muted sm">الفيديو النهائي بيوصلك بجودته الأصلية.</p></div>`;
  else if (cur.status === 'IN_REVIEW') turn = `<div class="cl-card cl-turn"><span class="cl-tag"><em></em>دورك هلأ</span>
      <h3>مرحلة «${esc(cur.name)}» جاهزة</h3>
      <p class="cl-muted sm">شوف النسخة اللي بعتها ${PROVIDER.name}، ووافق أو اطلب تعديل.</p>
      ${cur.previewUrl ? `<a class="cl-watch" href="${esc(cur.previewUrl)}" target="_blank" rel="noopener noreferrer"><span class="cl-play">${icon('play')}</span><span><b>شاهد النسخة</b><small dir="ltr">${esc(cur.previewUrl.replace(/^https?:\/\//, '').slice(0, 40))}</small></span></a>` : ''}
      <div class="cl-revise" id="revise" hidden>
        <label class="cl-lbl" for="note">شو بدك نعدّل؟</label>
        <textarea id="note" class="cl-input" rows="3" maxlength="2000" placeholder="مثال: غيّر الموسيقى، وخلّي الشعار أكبر"></textarea>
        <span class="cl-muted sm">هاي بتستهلك جولة من ${left} ضايلات.</span>
      </div></div>`;
  else turn = `<div class="cl-card cl-turn wait"><span class="cl-tag blue">${icon('hourglass')} قيد التنفيذ</span>
      <h3>${PROVIDER.name} شغّال على «${esc(cur.name)}»</h3>
      <p class="cl-muted sm">لما تجهز بتلاقي هون نسخة تشوفها وتوافق عليها.</p>
      ${cur.revisionNote ? `<div class="cl-quote"><span>ملاحظتك على التعديل</span>${esc(cur.revisionNote)}</div>` : ''}</div>`;

  const stIcon = s => s.status === 'APPROVED' ? icon('check') : s.status === 'IN_PROGRESS' ? icon('hourglass') : s.sequenceNo;
  const stText = s => s.status === 'APPROVED' ? fmtDate(s.approvedAt) : s.status === 'IN_REVIEW' ? 'بانتظارك' : s.status === 'IN_PROGRESS' ? 'قيد التنفيذ' : 'لسا';

  clientShell(`
    <div class="cl-top"><span class="cl-avatar">${firstName(order.clientName)[0] || '؟'}</span>
      <div class="cl-who"><b>أهلًا ${firstName(order.clientName)}</b><small>${orderCode(order.id)} · ${svc.name}</small></div>
      <button class="cl-rbtn" type="button" id="refresh" aria-label="تحديث">${icon('refresh-cw')}</button></div>
    <div class="cl-card cl-prog">
      <div class="cl-donut" style="--p:${pct}"><div><b>${pct}%</b><small>من الطلب</small></div></div>
      <div><h2>${done} من ${stages.length}</h2><p class="cl-muted sm">مراحل خلصت ووافقت عليها</p></div>
    </div>
    <div class="cl-stats">
      <div class="cl-card cl-stat"><div class="k">${icon('calendar-days')}التسليم</div><b>${fmtDate(order.deadline)}</b></div>
      <div class="cl-card cl-stat"><div class="k">${icon('rotate-ccw')}جولات التعديل</div><b>${cur ? left : '—'} <small>${cur ? 'من ' + cur.includedRounds + ' بهاي المرحلة' : ''}</small></b></div>
    </div>
    ${turn}
    <div class="cl-card cl-ai" id="clAi"></div>
    <div class="cl-card cl-steps">${stages.map(s => `
      <div class="cl-st ${s.status}"><i>${stIcon(s)}</i><b>${esc(s.name)}</b><span>${stText(s)}</span></div>`).join('')}
    </div>
    <div class="cl-card"><span class="cl-lbl">طلبك باختصار</span>
      <p class="cl-muted" style="line-height:1.8">${esc(order.purpose)}${order.durationSeconds ? ' · ' + order.durationSeconds + ' ثانية' : ''}</p></div>
    ${cur && cur.status === 'IN_REVIEW' ? `
    <div class="cl-dock" id="dock">
      <button class="cl-rev" type="button" id="revBtn" aria-label="بدي تعديلات" ${left <= 0 ? 'disabled title="خلصت جولات التعديل"' : ''}>${icon('pencil-line')}<small>${left}</small></button>
      <button class="cl-ok" type="button" id="okBtn">${icon('check')}<span>موافق، كمّل</span></button>
    </div>` : ''}`);

  document.getElementById('refresh').addEventListener('click', () => clientTrack(token));
  clientAiCard(order.id);
  if (!cur || cur.status !== 'IN_REVIEW') return;

  const revise = document.getElementById('revise'), okBtn = document.getElementById('okBtn'), revBtn = document.getElementById('revBtn');
  let mode = 'approve';
  revBtn.addEventListener('click', () => {
    mode = mode === 'approve' ? 'revise' : 'approve';
    revise.hidden = mode === 'approve';
    revBtn.innerHTML = mode === 'revise' ? icon('x') : `${icon('pencil-line')}<small>${left}</small>`;
    okBtn.innerHTML = mode === 'revise' ? `${icon('send')}<span>أرسل التعديل</span>` : `${icon('check')}<span>موافق، كمّل</span>`;
    okBtn.classList.toggle('dark', mode === 'revise');
    if (mode === 'revise') document.getElementById('note').focus();
  });
  okBtn.addEventListener('click', async () => {
    const note = document.getElementById('note').value.trim();
    if (mode === 'revise' && !note) return toast('اكتب شو بدك نعدّل', true);
    okBtn.disabled = true;
    try {
      if (mode === 'approve') {
        const up = await api('PUT', `/api/stages/${cur.id}/status`, { status: 'APPROVED' });
        const next = stages.find(s => s.sequenceNo > up.sequenceNo && s.status === 'WAITING');
        if (next) await api('PUT', `/api/stages/${next.id}/status`, { status: 'IN_PROGRESS' });
        toast(`شكرًا! وافقت على «${up.name}»` + (next ? ` و${PROVIDER.name} بلّش بـ «${next.name}»` : ''));
      } else {
        const up = await api('PUT', `/api/stages/${cur.id}/status`, { status: 'IN_PROGRESS', note });
        toast(`وصلت ملاحظتك لـ ${PROVIDER.name}. ضايلك ${up.includedRounds - up.usedRounds} جولة`);
      }
    } catch (err) { toast(err.message, true); }
    clientTrack(token);
  });
}


// =====================================================================
//  AI MONTAGE (AI Montage Service, through the gateway)
//    GET  /api/templates, /api/templates/{id}
//    POST /api/edit-jobs  · GET /api/edit-jobs?orderId= · GET /api/edit-jobs/{id}/spec
//    PUT  /api/edit-jobs/{id}/status
// =====================================================================
Object.assign(ICONS, {
  upload: '<path d="M12 3v12" /> <path d="m17 8-5-5-5 5" /> <path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4" />',
  sparkles: '<path d="M9.94 15.5A2 2 0 0 0 8.5 14.06l-6.14-1.58a.5.5 0 0 1 0-.96L8.5 9.94A2 2 0 0 0 9.94 8.5l1.58-6.14a.5.5 0 0 1 .96 0L14.06 8.5A2 2 0 0 0 15.5 9.94l6.14 1.58a.5.5 0 0 1 0 .96L15.5 14.06a2 2 0 0 0-1.44 1.44l-1.58 6.14a.5.5 0 0 1-.96 0z" />'
});
const GENRE_AR = { HUMANITARIAN: 'إنساني', DOCUMENTARY: 'وثائقي', COMMERCIAL: 'إعلاني', CUSTOM: 'مرجع خاص', AI_VIDEO: 'فيديو ذكاء اصطناعي' };
const JOB_STATUS = { SPEC_READY: ['الـ spec جاهز', 'IN_REVIEW'], IN_EDITING: ['الـ AI agent بيمنتج', 'IN_PROGRESS'], DELIVERED: ['اتسلّم', 'APPROVED'] };
const jobChip = s => `<span class="chip ${(JOB_STATUS[s] || [])[1] || 'WAITING'}">${s}</span>`;
const fmtDur = s => s ? (s >= 60 ? Math.floor(s / 60) + ':' + String(s % 60).padStart(2, '0') : s + ' ث') : '—';
const Q_AR = {
  'Who is the donor or organization to thank (name and logo colour)?': 'مين المتبرع أو المؤسسة اللي بنشكرها (الاسم ولون الشعار)؟',
  'What was distributed and how many items?': 'شو اللي انوزّع وقديش؟',
  'Where and when did the distribution happen?': 'وين ومتى صار التوزيع؟',
  'Which testimony opens the film?': 'أي شهادة بتفتح الفيلم؟',
  'Which two-part titles should appear (box word / big word)?': 'شو العناوين (كلمة الصندوق / الكلمة الكبيرة)؟',
  'What is the strongest sentence to open with?': 'شو أقوى جملة نفتتح فيها؟',
  'Who are the speakers and which interview files belong to each?': 'مين المتحدثين، وأي ملف لكل واحد؟',
  'Which rush or archive footage can be used?': 'أي لقطات راش أو أرشيف ممكن نستخدم؟',
  'What is the title that appears at the end?': 'شو العنوان اللي بيظهر بالآخر؟',
  'What is the brand or event name?': 'شو اسم البراند أو الفعالية؟',
  'Which logo and sponsor logos must appear at the end?': 'أي شعارات (والرعاة) لازم تظهر بالنهاية؟',
  'Which platform: Instagram, TikTok or Snapchat?': 'لأي منصة: إنستغرام، تيك توك، سناب؟',
  'Which moments must not be missed?': 'شو اللحظات اللي ما لازم تنتسى؟',
  'Which verse or text is recited (with the audio file)?': 'شو النص أو البيت اللي بينقرأ (مع ملف الصوت)؟',
  'Which word of each line is the key word in the red box?': 'أي كلمة بكل سطر بتكون بالصندوق الأحمر؟',
  'Which organization logo closes the reel?': 'شعار أي مؤسسة بيسكّر الريل؟'
};
Object.assign(Q_AR, {
  'What is the product name?': 'شو اسم المنتج؟',
  'What problem does it solve for the customer?': 'شو المشكلة اللي بيحلها للزبون؟',
  'How is it used (dose or steps)?': 'كيف بينستخدم (الكمية أو الخطوات)؟',
  'What result can we honestly promise?': 'شو النتيجة اللي بنقدر نوعد فيها بصدق؟',
  'Which platform and what is the call to action?': 'لأي منصة، وشو الدعوة للشراء (العرض)؟',
  'Who should talk: a woman or a man, and which language or dialect?': 'مين بيحكي: بنت ولا شب، وبأي لغة أو لهجة؟',
  'What is the one message the viewer must remember?': 'شو الرسالة الوحيدة اللي لازم المشاهد يتذكرها؟',
  'What is the video about, in one sentence?': 'عن شو الفيديو، بجملة وحدة؟'
});
const qAr = q => Q_AR[q] || q;
const GROUP_AR = {
  'Appeals / testimonies': 'المناشدات والشهادات', 'Organization speech': 'كلمة المؤسسة', 'Quantity and preparation': 'الكمية والتجهيز',
  'Distribution': 'التوزيع', 'General shots (camp, people)': 'لقطات عامة (المخيم والناس)', 'Logo': 'الشعار',
  'Interviews / speeches': 'المقابلات والكلمات', 'Rushes and archive': 'الراش والأرشيف', 'Event footage': 'لقطات الفعالية',
  'Logo and sponsor logos': 'الشعار وشعارات الرعاة', 'Product photos and videos': 'صور وفيديوهات المنتج',
  'Creator footage (optional)': 'لقطات صانع المحتوى (اختياري)', 'Recitation audio': 'صوت الإلقاء', 'Symbolic shots': 'لقطات رمزية',
  'Footage': 'اللقطات', 'Appeals / interviews (if any)': 'المناشدات أو المقابلات (إن وجدت)', 'General': 'عام'
};
const groupAr = g => GROUP_AR[g] || g;
const TASK_AR = [
  [/^Transcribe every file/, 'بنفرّغ المناشدات والكلمة بالذكاء الاصطناعي (Whisper)'],
  [/^Choose the strongest appeal/, 'بنختار أقوى جملة نفتتح فيها، وأحلى جمل الكلمة'],
  [/^Write the two-part titles/, 'بنكتب العناوين من كلام الناس'],
  [/^Sort the shots/, 'بنرتب اللقطات على مقاطع القالب'],
  [/^Transcribe all interviews/, 'بنفرّغ المقابلات ونحدد الجمل'],
  [/^Choose the strongest opening sentence/, 'بنختار جملة الافتتاح وجملة الختام'],
  [/^Build one continuous argument/, 'بنبني فكرة وحدة متصلة بين المتحدثين'],
  [/^Pick the key words/, 'بنختار الكلمات اللي بتظهر كتابة'],
  [/^Find the beat grid/, 'بنقص على إيقاع الموسيقى'],
  [/^Generate AI bridge shots/, 'بنولّد لقطات وصل بالذكاء الاصطناعي'],
  [/^Write the 5-line UGC script/, 'بنكتب سكريبت الإعلان من أجوبتك'],
  [/^If there is no creator footage/, 'إذا ما في لقطات، بنولّد صانع المحتوى بالذكاء الاصطناعي مع منتجك'],
  [/^Generate the voice-over/, 'بنعمل التعليق الصوتي والكتابة كلمة كلمة'],
  [/^Transcribe the recitation/, 'بنفرّغ الإلقاء بتوقيت كل كلمة'],
  [/^Choose the key word of each line/, 'بنختار الكلمة المميزة بكل سطر'],
  [/^Analyse the primary reference/, 'بنحلل فيديوك المرجعي فريم فريم'],
  [/^Transcribe any speech files/, 'بنفرّغ أي كلام بالمواد ونختار الجمل'],
  [/^Map the client's footage/, 'بنركّب لقطاتك على نفس أسلوب المرجع'],
  [/^Analyse the reference video shot by shot/, 'بنحلل الفيديو المرجعي لقطة لقطة'],
  [/^Write one AI generation prompt/, 'بنكتب وصف لكل لقطة من التحليل'],
  [/^Generate the shots with the product photos/, 'بنولّد اللقطات بصور منتجك الحقيقية']
];
const taskAr = p => (TASK_AR.find(([r]) => r.test(p)) || [, p])[1];
const secAr = s => s ? (Object.entries(SECTION_AR).find(([k]) => s.startsWith(k)) || [, s])[1] : 'عام';
const SECTION_AR = {
  'Opening (2-3s)': 'الافتتاحية', 'Testimony': 'الشهادة', 'Suffering + titles': 'المعاناة والعناوين',
  'Quantity and preparation of the aid': 'الكمية', 'Distribution peak': 'التوزيع', 'Joy and reactions': 'الفرحة',
  'Thanks to the donor + logo': 'الشكر'
};

// ---------- provider: templates library ----------
async function templatesPage() {
  view.innerHTML = '<p class="muted">جاري التحميل…</p>';
  const list = (await api('GET', '/api/templates')).sort((x, y) => (x.genre === 'CUSTOM') - (y.genre === 'CUSTOM') || x.id - y.id);
  view.innerHTML = `
    <div class="topbar">
      <div><h1>قوالب المونتاج</h1><p>كل قالب مأخوذ من فيديو مرجعي: أسلوب المونتاج، أسئلة العميل، ومعايير التقييم</p></div>
      <span class="muted small">GET /api/templates · AI Montage Service</span>
    </div>
    <div class="tpl-grid">${list.map(t => `
      <a class="card tpl-card" href="#/template/${t.id}">
        <span class="tpl-thumb">${icon('play')}<small>${esc(t.aspectRatio || '')}</small></span>
        <b>${esc(t.nameAr || t.name)}</b>
        <span class="muted small">${GENRE_AR[t.genre] || t.genre} · ${fmtDur(t.targetDurationSeconds)}</span>
        <span class="tpl-tags"><span class="chip WAITING">${t.sections.length} مقاطع</span><span class="chip WAITING">${t.questions.length} أسئلة</span><span class="chip WAITING">${t.evaluationCriteria.length} معايير</span></span>
      </a>`).join('')}</div>`;
}

// ---------- provider: one template ----------
async function templatePage(id) {
  view.innerHTML = '<p class="muted">جاري التحميل…</p>';
  const t = await api('GET', '/api/templates/' + id);
  view.innerHTML = `
    <div class="topbar">
      <div><h1>${esc(t.nameAr || t.name)}</h1><p>${esc(t.description || '')}</p></div>
      <div class="actions"><span class="chip IN_REVIEW">${t.genre}</span><a class="btn secondary" href="#/templates">رجوع للقوالب</a></div>
    </div>
    <div class="order-grid">
      <div class="card"><div class="table-head"><h2>المقاطع بالترتيب</h2><span class="muted small">${t.aspectRatio} · ${fmtDur(t.targetDurationSeconds)}</span></div>
        ${t.sections.map((s, i) => `<div class="stage WAITING"><span class="num">${i + 1}</span><div class="info"><b dir="ltr" style="text-align:right">${esc(s)}</b></div></div>`).join('')}
      </div>
      <div class="side-col">
        <div class="card brief"><h2>الأسلوب</h2><dl dir="ltr" style="text-align:left">
          <dt>Pacing</dt><dd>${esc(t.pacing)}</dd><dt>Captions</dt><dd>${esc(t.captionStyle)}</dd>
          <dt>Music</dt><dd>${esc(t.musicStyle)}</dd><dt>Color</dt><dd>${esc(t.colorLook)}</dd></dl></div>
        <div class="card brief"><h2>أسئلة العميل (${t.questions.length})</h2><ul class="q-list">${t.questions.map(q => `<li>${esc(qAr(q))}</li>`).join('')}</ul></div>
        <div class="card brief"><h2>مجلدات المواد</h2><ul class="q-list">${t.footageGroups.map(g => `<li>${esc(groupAr(g))}</li>`).join('')}</ul></div>
        <div class="card brief ai-card"><h2>${icon('sparkles')} شغل الـ AI قبل المونتاج</h2><ul class="q-list">${t.preparationTasks.map(p => `<li>${esc(taskAr(p))}</li>`).join('')}</ul></div>
        <div class="card brief"><h2>معايير التقييم الخاصة</h2><ul class="q-list" dir="ltr">${t.evaluationCriteria.map(c => `<li>${esc(c)}</li>`).join('')}</ul></div>
      </div>
    </div>`;
}

// ---------- provider: AI card inside the order page ----------
async function aiCard(orderId) {
  const box = document.getElementById('aiCard');
  if (!box) return;
  try {
    const jobs = await api('GET', '/api/edit-jobs?orderId=' + orderId);
    if (!jobs.length) { box.remove(); return; }
    const j = jobs[0];
    let t = null; try { t = await api('GET', '/api/templates/' + j.templateId); } catch { }
    box.innerHTML = `
      <div class="table-head"><h2>${icon('sparkles')} مهمة المونتاج (AI)</h2>${jobChip(j.status)}</div>
      <p style="margin:0 0 4px">القالب: <b>${esc(t ? (t.nameAr || t.name) : '#' + j.templateId)}</b></p>
      <p class="muted small" style="margin:0 0 12px">${j.footage.length} لقطات · ${Object.keys(j.answers).length} أجوبة · ${j.references.length} مراجع</p>
      <div class="actions"><a class="btn sm" href="#/job/${j.id}">افتح الـ Edit Spec</a>
        ${j.status === 'SPEC_READY' ? `<button class="btn sm secondary" id="startJob">ابدأ التنفيذ</button>` : ''}</div>`;
    document.getElementById('startJob')?.addEventListener('click', async () => {
      try { await api('PUT', `/api/edit-jobs/${j.id}/status`, { status: 'IN_EDITING', note: 'Claude agent started' }); toast('بلّش التنفيذ بالـ AI agent'); }
      catch (err) { toast(err.message, true); }
      aiCard(orderId);
    });
  } catch (err) {
    box.innerHTML = `<h2>مهمة المونتاج (AI)</h2><p class="muted small">خدمة المونتاج مش متاحة هلأ: ${esc(err.message)}</p>`;
  }
}

// ---------- provider: edit spec + delivery ----------
async function jobPage(id) {
  view.innerHTML = '<p class="muted">جاري التحميل…</p>';
  const j = await api('GET', '/api/edit-jobs/' + id);
  const specText = await fetch('/api/edit-jobs/' + id + '/spec').then(r => r.text());
  let order = null; try { order = await api('GET', '/api/orders/' + j.orderId); } catch { }
  const steps = ['SPEC_READY', 'IN_EDITING', 'DELIVERED'];
  const at = j.status === 'DELIVERED' ? steps.length : steps.indexOf(j.status);
  view.innerHTML = `
    <div class="topbar">
      <div><h1>مهمة المونتاج #${j.id}</h1><p>طلب ${orderCode(j.orderId)}${order ? ' · ' + esc(order.clientName) : ''}</p></div>
      <div class="actions">${jobChip(j.status)}<a class="btn secondary" href="#/order/${j.orderId}">رجوع للطلب</a></div>
    </div>
    <div class="order-grid job-grid">
      <div class="card"><div class="table-head"><h2>الـ Edit Spec</h2><button class="btn sm secondary" id="copySpec">${icon('copy')} نسخ</button></div>
        <pre class="spec" dir="ltr">${esc(specText)}</pre>
        <p class="api-hint">GET /api/edit-jobs/${j.id}/spec → input of the AI executor</p></div>
      <div class="side-col">
        <div class="card"><h2>حالة المهمة</h2>
          ${steps.map((s, i) => `<div class="job-step ${i < at ? 'done' : i === at ? 'now' : ''}"><span>${i < at ? icon('check') : i + 1}</span><b>${s}</b><small>${JOB_STATUS[s][0]}</small></div>`).join('')}
          ${j.status === 'SPEC_READY' ? `<button class="btn" id="start" style="width:100%;margin-top:10px">ابدأ التنفيذ</button>` : ''}
        </div>
        ${j.status === 'IN_EDITING' ? `
        <form class="card" id="deliver" novalidate><h2>تسليم النتيجة</h2>
          <div class="field"><label for="resultUrl">رابط الفيديو الناتج *</label><input id="resultUrl" dir="ltr" placeholder="https://vimeo.com/…"></div>
          <div class="field"><label for="jobNote">ملاحظة</label><input id="jobNote" placeholder="نُفّذ على أسلوب المرجع"></div>
          <button class="btn" type="submit" style="width:100%">سلّم للعميل</button>
          <button class="btn secondary sm" type="button" id="backSpec" style="width:100%;margin-top:8px">رجّع الـ spec للتصحيح</button>
        </form>` : ''}
        ${j.status === 'DELIVERED' ? `<div class="card"><h2>الفيديو الناتج</h2><a class="link" href="${esc(j.resultUrl)}" target="_blank" rel="noopener noreferrer" dir="ltr">${esc(j.resultUrl)}</a><p class="muted small">${esc(j.note || '')}</p></div>` : ''}
        ${j.primaryReference ? `<div class="card brief ai-card"><h2>${icon('link')} الفيديو المرجعي (تحليل فريم فريم)</h2><p style="margin:0 0 6px">«${esc(j.primaryReference.likedAspect)}»</p><a class="small link" dir="ltr" href="${esc(j.primaryReference.url)}" target="_blank" rel="noopener noreferrer">${esc(j.primaryReference.url)}</a></div>` : ''}
        ${j.references.length ? `<div class="card brief"><h2>مراجع العميل</h2>${j.references.map(r => `<p style="margin:0 0 10px"><span class="chip IN_REVIEW">${esc(secAr(r.section))}</span> «${esc(r.likedAspect)}»<br><a class="small link" dir="ltr" href="${esc(r.url)}" target="_blank" rel="noopener noreferrer">${esc(r.url)}</a></p>`).join('')}</div>` : ''}
      </div>
    </div>`;
  document.getElementById('copySpec').addEventListener('click', e => copyText(specText, e.currentTarget));
  document.getElementById('start')?.addEventListener('click', async () => {
    try { await api('PUT', `/api/edit-jobs/${id}/status`, { status: 'IN_EDITING', note: 'Claude agent started' }); toast('بلّش التنفيذ'); }
    catch (err) { toast(err.message, true); }
    jobPage(id);
  });
  document.getElementById('backSpec')?.addEventListener('click', async () => {
    try { await api('PUT', `/api/edit-jobs/${id}/status`, { status: 'SPEC_READY', note: 'spec corrected' }); toast('رجعت المهمة لـ SPEC_READY'); }
    catch (err) { toast(err.message, true); }
    jobPage(id);
  });
  document.getElementById('deliver')?.addEventListener('submit', async e => {
    e.preventDefault();
    const url = document.getElementById('resultUrl').value.trim(), note = document.getElementById('jobNote').value.trim();
    if (!/^https?:\/\/./.test(url)) return toast('حط رابط الفيديو الناتج (يبدأ بـ https://)', true);
    try {
      await api('PUT', `/api/edit-jobs/${id}/status`, { status: 'DELIVERED', resultUrl: url, note: note || null });
      // the edited video goes to the client for review on the current stage
      const stages = await api('GET', '/api/stages?orderId=' + j.orderId);
      const cur = stages.find(s => s.status === 'IN_PROGRESS');
      if (cur) await api('PUT', `/api/stages/${cur.id}/status`, { status: 'IN_REVIEW', previewUrl: url });
      toast('اتسلّم الفيديو' + (cur ? ` وصار بانتظار مراجعة العميل بمرحلة «${cur.name}»` : ''));
    } catch (err) { toast(err.message, true); }
    jobPage(id);
  });
}

// ---------- client: AI card on the tracking page ----------
async function clientAiCard(orderId) {
  const box = document.getElementById('clAi');
  if (!box) return;
  try {
    const jobs = await api('GET', '/api/edit-jobs?orderId=' + orderId);
    if (!jobs.length) { box.remove(); return; }
    const j = jobs[0];
    let t = null; try { t = await api('GET', '/api/templates/' + j.templateId); } catch { }
    const txt = { SPEC_READY: 'جهزنا مواصفات المونتاج', IN_EDITING: 'الذكاء الاصطناعي بيمنتج الفيديو هلأ', DELIVERED: 'الفيديو جاهز ووصلك للمراجعة' }[j.status];
    box.innerHTML = `<span class="cl-tag purple">${icon('sparkles')} مونتاج بالذكاء الاصطناعي</span>
      <h3>${txt}</h3><p class="cl-muted sm">قالب «${esc(t ? (t.nameAr || t.name) : '')}» · ${j.references.length} مراجع من اختيارك</p>`;
  } catch { box.remove(); }
}

// ---------- router ----------
async function route() {
  const h = location.hash || '#/';
  const isClient = h.startsWith('#/link') || h.startsWith('#/track/');
  document.body.classList.toggle('client-mode', isClient);
  if (isClient) {
    try { h.startsWith('#/track/') ? await clientTrack(h.split('/')[2]) : clientOrder(); }
    catch (err) { clientShell(`<div class="cl-done"><h1>في مشكلة بالاتصال</h1><p class="cl-muted">${esc(err.message)}</p></div>`); }
    window.scrollTo(0, 0);
    return;
  }
  document.querySelectorAll('nav a[data-nav]').forEach(a =>
    a.classList.toggle('active', (a.dataset.nav === 'new' && h === '#/new') || (a.dataset.nav === 'templates' && h.startsWith('#/template')) || (a.dataset.nav === 'dashboard' && h !== '#/new' && !h.startsWith('#/template'))));
  try {
    if (h === '#/new') newOrder();
    else if (h === '#/templates') await templatesPage();
    else if (h.startsWith('#/template/')) await templatePage(h.split('/')[2]);
    else if (h.startsWith('#/job/')) await jobPage(h.split('/')[2]);
    else if (h.startsWith('#/order/')) await orderPage(h.split('/')[2]);
    else await dashboard();
  } catch (err) {
    view.innerHTML = `<div class="card empty">في مشكلة بالاتصال بالخدمات: ${esc(err.message)}<br>
      <span class="small">تأكد إنه كل الـ containers شغّالة، واستنى دقيقة بعد التشغيل لحد ما تسجّل بالـ Discovery Server.</span></div>`;
  }
}
window.addEventListener('hashchange', route);
route();
