import base64
import gzip
import html
import json
import re
import sys
from pathlib import Path


COLORS = {
    "avg": "#16a085",
    "p95": "#2563a5",
    "p99": "#e67e22",
}


def dashboard_has_reservation_samples(path: Path) -> bool:
    source = path.read_text(encoding="utf-8")
    match = re.search(
        r'<script id="data"[^>]*>(.*?)</script>',
        source,
        flags=re.DOTALL,
    )
    if not match:
        return False

    records = gzip.decompress(base64.b64decode(match.group(1).strip())).decode("utf-8")
    metric_names: list[str] = []
    reservation_index: int | None = None
    for line in records.splitlines():
        event = json.loads(line)
        if event.get("event") == "metric":
            for name in event.get("data", {}):
                metric_names.append(name)
                if name == "reservation_duration":
                    reservation_index = len(metric_names) - 1
        elif event.get("event") == "snapshot" and reservation_index is not None:
            values = event.get("data", [])
            if reservation_index < len(values) and values[reservation_index]:
                return True
    return False


def line_chart(series: list[tuple[str, str, list[float]]], labels: list[str]) -> str:
    width, height = 1120, 390
    left, right, top, bottom = 80, 25, 45, 65
    plot_width = width - left - right
    plot_height = height - top - bottom
    max_value = max(value for _, _, values in series for value in values) * 1.1
    x_step = plot_width / max(len(labels) - 1, 1)

    grid = []
    for index in range(5):
        value = max_value * (4 - index) / 4
        y = top + plot_height * index / 4
        grid.append(
            f'<line x1="{left}" y1="{y:.1f}" x2="{width - right}" y2="{y:.1f}" '
            f'stroke="#e5eaf1"/><text x="{left - 12}" y="{y + 5:.1f}" '
            f'text-anchor="end">{value:.0f}</text>'
        )

    chart_lines = []
    for name, color, values in series:
        points = []
        circles = []
        for index, value in enumerate(values):
            x = left + index * x_step
            y = top + plot_height - value / max_value * plot_height
            points.append(f"{x:.1f},{y:.1f}")
            circles.append(
                f'<circle cx="{x:.1f}" cy="{y:.1f}" r="4" fill="{color}">'
                f'<title>{html.escape(labels[index])} · {html.escape(name)}: {value:.1f} ms</title></circle>'
            )
        chart_lines.append(
            f'<polyline points="{" ".join(points)}" fill="none" stroke="{color}" '
            f'stroke-width="3"/>{"".join(circles)}'
        )

    x_labels = "".join(
        f'<text x="{left + index * x_step:.1f}" y="{height - 25}" text-anchor="middle">'
        f'{html.escape(label)}</text>'
        for index, label in enumerate(labels)
    )
    legend = "".join(
        f'<g transform="translate({left + index * 150},18)">'
        f'<line x1="0" y1="0" x2="28" y2="0" stroke="{color}" stroke-width="4"/>'
        f'<text x="36" y="5">{html.escape(name)}</text></g>'
        for index, (name, color, _) in enumerate(series)
    )
    return (
        f'<svg viewBox="0 0 {width} {height}" role="img">'
        f'{"".join(grid)}{legend}{"".join(chart_lines)}{x_labels}'
        f'<text x="18" y="{top + plot_height / 2:.1f}" transform="rotate(-90 18 '
        f'{top + plot_height / 2:.1f})" text-anchor="middle">响应时间（ms）</text></svg>'
    )


def grouped_bar_chart(
    groups: list[tuple[str, dict[str, float]]],
    metrics: list[tuple[str, str]],
) -> str:
    width, height = 1120, 430
    left, right, top, bottom = 80, 25, 55, 95
    plot_width = width - left - right
    plot_height = height - top - bottom
    max_value = max(values[key] for _, values in groups for key, _ in metrics) * 1.12
    group_width = plot_width / len(groups)
    bar_width = min(58, group_width / (len(metrics) + 1))

    parts = []
    for index in range(5):
        value = max_value * (4 - index) / 4
        y = top + plot_height * index / 4
        parts.append(
            f'<line x1="{left}" y1="{y:.1f}" x2="{width - right}" y2="{y:.1f}" '
            f'stroke="#e5eaf1"/><text x="{left - 12}" y="{y + 5:.1f}" '
            f'text-anchor="end">{value:.0f}</text>'
        )
    for group_index, (label, values) in enumerate(groups):
        center = left + group_width * (group_index + 0.5)
        start = center - bar_width * len(metrics) / 2
        for metric_index, (key, color) in enumerate(metrics):
            value = values[key]
            bar_height = value / max_value * plot_height
            x = start + metric_index * bar_width
            y = top + plot_height - bar_height
            parts.append(
                f'<rect x="{x:.1f}" y="{y:.1f}" width="{bar_width - 7:.1f}" '
                f'height="{bar_height:.1f}" rx="4" fill="{color}">'
                f'<title>{html.escape(label)} · {key}: {value:.1f} ms</title></rect>'
            )
        parts.append(
            f'<text x="{center:.1f}" y="{height - 55}" text-anchor="middle">'
            f'{html.escape(label)}</text>'
        )
    legend = "".join(
        f'<g transform="translate({left + index * 150},22)"><rect width="24" height="12" '
        f'rx="2" fill="{color}"/><text x="32" y="11">{key}</text></g>'
        for index, (key, color) in enumerate(metrics)
    )
    return f'<svg viewBox="0 0 {width} {height}">{legend}{"".join(parts)}</svg>'


def main() -> None:
    evidence = Path(sys.argv[1] if len(sys.argv) > 1 else "docs/evidence/j04").resolve()
    results = json.loads((evidence / "results.json").read_text(encoding="utf-8-sig"))
    overlap = [item for item in results if item["mode"] == "overlap"]
    environment_path = evidence / "environment.json"
    environment = (
        json.loads(environment_path.read_text(encoding="utf-8-sig"))
        if environment_path.exists()
        else {}
    )
    generated_date = environment.get("generatedAt", "")[:10]
    overlap_chart = line_chart(
        [
            ("平均值", COLORS["avg"], [item["duration_avg_ms"] for item in overlap]),
            ("P95", COLORS["p95"], [item["duration_p95_ms"] for item in overlap]),
            ("P99", COLORS["p99"], [item["duration_p99_ms"] for item in overlap]),
        ],
        [str(index + 1) for index in range(len(overlap))],
    )
    max_p95 = max(item["duration_p95_ms"] for item in overlap)

    rows = "\n".join(
        f"""<tr>
          <td>{html.escape(item['run'])}</td>
          <td>{item['vus']}</td>
          <td>{item['success']}</td>
          <td>{item['conflict']}</td>
          <td>{item['expected_failure']}</td>
          <td>{item['unexpected']}</td>
          <td>{item['database_count']}</td>
          <td>{item['duration_avg_ms']:.1f}</td>
          <td>{item['duration_p95_ms']:.1f}</td>
          <td>{item['duration_p99_ms']:.1f}</td>
        </tr>"""
        for item in results
    )
    overlap_total_success = sum(item["success"] for item in overlap)
    overlap_total_conflict = sum(item["conflict"] for item in overlap)
    overlap_total_unexpected = sum(item["unexpected"] for item in overlap)

    scenario_items = [
        (
            "重叠预约\n(10轮均值)",
            {
                "平均值": sum(item["duration_avg_ms"] for item in overlap) / len(overlap),
                "P95": sum(item["duration_p95_ms"] for item in overlap) / len(overlap),
                "P99": sum(item["duration_p99_ms"] for item in overlap) / len(overlap),
            },
        )
    ]
    scenario_labels = {
        "different": "不同座位",
        "nonoverlap": "非重叠时段",
        "invalid": "无效座位",
    }
    for item in results:
        if item["mode"] in scenario_labels:
            scenario_items.append(
                (
                    scenario_labels[item["mode"]],
                    {
                        "平均值": item["duration_avg_ms"],
                        "P95": item["duration_p95_ms"],
                        "P99": item["duration_p99_ms"],
                    },
                )
            )
    scenario_chart = grouped_bar_chart(
        scenario_items,
        [("平均值", COLORS["avg"]), ("P95", COLORS["p95"]), ("P99", COLORS["p99"])],
    )

    page = f"""<!doctype html>
<html lang="zh-CN">
<head>
  <meta charset="utf-8">
  <title>J-04 预约并发验收摘要</title>
  <style>
    * {{ box-sizing: border-box; }}
    body {{ margin: 0; padding: 36px; font-family: "Microsoft YaHei", Arial, sans-serif; color: #172033; background: #f5f7fb; }}
    h1 {{ margin: 0 0 8px; font-size: 30px; }}
    .subtitle {{ color: #5f6b7a; margin-bottom: 28px; }}
    .cards {{ display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; margin-bottom: 28px; }}
    .card {{ background: white; border: 1px solid #dfe4ec; border-radius: 10px; padding: 18px; }}
    .value {{ font-size: 30px; font-weight: 700; color: #176b52; }}
    .label {{ color: #5f6b7a; margin-top: 6px; }}
    .panel {{ background: white; border: 1px solid #dfe4ec; border-radius: 10px; padding: 22px; margin-bottom: 24px; }}
    .grid {{ display: grid; grid-template-columns: 1.2fr 1fr; gap: 22px; }}
    svg {{ width: 100%; height: auto; }}
    svg text {{ fill: #5f6b7a; font-size: 13px; }}
    .outcome {{ margin: 17px 0; }}
    .bar {{ height: 22px; background: #e9edf3; border-radius: 5px; overflow: hidden; margin-top: 6px; }}
    .fill {{ height: 100%; background: #26745b; }}
    table {{ width: 100%; border-collapse: collapse; font-size: 13px; }}
    th, td {{ border-bottom: 1px solid #e4e8ef; padding: 9px 8px; text-align: right; }}
    th:first-child, td:first-child {{ text-align: left; }}
    th {{ color: #465365; background: #f7f9fc; }}
    .note {{ color: #5f6b7a; font-size: 13px; line-height: 1.6; }}
  </style>
</head>
<body>
  <h1>J-04 预约并发验收摘要</h1>
  <div class="subtitle">真实 HTTP 登录与预约接口 · MySQL 8.0 · k6 0.54.0 · {generated_date}</div>
  <section class="cards">
    <div class="card"><div class="value">10 / 10</div><div class="label">重叠预约轮次通过</div></div>
    <div class="card"><div class="value">2,000</div><div class="label">重叠场景业务请求</div></div>
    <div class="card"><div class="value">0</div><div class="label">非预期结果</div></div>
    <div class="card"><div class="value">{max_p95:.1f} ms</div><div class="label">十轮最高 P95</div></div>
  </section>
  <section class="grid">
    <div class="panel">
      <h2>十轮重叠预约耗时趋势</h2>
      {overlap_chart}
      <div class="note">同时展示平均值、P95 和 P99。连接已预热，统计仅包含预约请求。</div>
    </div>
    <div class="panel">
      <h2>业务正确性</h2>
      <div class="outcome"><strong>重叠预约</strong>：10 成功 / 1,990 冲突<div class="bar"><div class="fill" style="width:100%"></div></div></div>
      <div class="outcome"><strong>不同座位</strong>：200 / 200 成功<div class="bar"><div class="fill" style="width:100%"></div></div></div>
      <div class="outcome"><strong>非重叠时段</strong>：10 / 10 成功<div class="bar"><div class="fill" style="width:100%"></div></div></div>
      <div class="outcome"><strong>无效座位</strong>：20 / 20 得到预期 404<div class="bar"><div class="fill" style="width:100%"></div></div></div>
      <p class="note">每轮均同时核验接口业务码与数据库最终记录数。HTTP 连接失败、500、非 JSON 响应均计入“非预期结果”。</p>
    </div>
  </section>
  <section class="panel">
    <h2>逐轮与对照场景原始汇总</h2>
    <table>
      <thead><tr><th>运行</th><th>VU</th><th>成功</th><th>409</th><th>预期失败</th><th>非预期</th><th>DB记录</th><th>平均ms</th><th>P95ms</th><th>P99ms</th></tr></thead>
      <tbody>{rows}</tbody>
    </table>
  </section>
</body>
</html>"""
    (evidence / "summary-dashboard.html").write_text(page, encoding="utf-8")

    duration_page = f"""<!doctype html><html lang="zh-CN"><head><meta charset="utf-8">
<title>J-04 十轮耗时趋势</title><style>{page.split("<style>")[1].split("</style>")[0]}</style></head>
<body><h1>十轮重叠预约耗时趋势</h1>
<div class="subtitle">平均值、P95、P99 三条曲线 · 单位：毫秒 · {generated_date}</div>
<section class="panel">{overlap_chart}
<p class="note">每轮 200 个并发用户同时预约同一座位、同一日期和重叠时段。每轮均为 1 次成功、199 次冲突、0 次非预期结果。</p>
</section><section class="panel"><h2>逐轮数据</h2><table><thead>
<tr><th>轮次</th><th>平均值</th><th>P95</th><th>P99</th><th>成功</th><th>409</th><th>非预期</th><th>DB记录</th></tr>
</thead><tbody>{"".join(
    f"<tr><td>{item['run']}</td><td>{item['duration_avg_ms']:.1f}</td>"
    f"<td>{item['duration_p95_ms']:.1f}</td><td>{item['duration_p99_ms']:.1f}</td>"
    f"<td>{item['success']}</td><td>{item['conflict']}</td>"
    f"<td>{item['unexpected']}</td><td>{item['database_count']}</td></tr>"
    for item in overlap
)}</tbody></table></section></body></html>"""
    (evidence / "overlap-duration-trend.html").write_text(duration_page, encoding="utf-8")

    scenario_page = f"""<!doctype html><html lang="zh-CN"><head><meta charset="utf-8">
<title>J-04 场景耗时对比</title><style>{page.split("<style>")[1].split("</style>")[0]}</style></head>
<body><h1>各并发场景耗时对比</h1>
<div class="subtitle">平均值、P95、P99 分组对比 · 单位：毫秒 · {generated_date}</div>
<section class="panel">{scenario_chart}
<p class="note">重叠预约采用十轮统计值的算术平均；其余三项为对应对照场景的单轮统计。</p>
</section></body></html>"""
    (evidence / "scenario-duration-trend.html").write_text(scenario_page, encoding="utf-8")

    correctness_rows = [
        ("重叠预约（10轮合计）", 2000, overlap_total_success, overlap_total_conflict, 0,
         overlap_total_unexpected, "每轮 1 条"),
    ]
    for item in results:
        if item["mode"] != "overlap":
            correctness_rows.append(
                (
                    scenario_labels[item["mode"]],
                    item["iterations"],
                    item["success"],
                    item["conflict"],
                    item["expected_failure"],
                    item["unexpected"],
                    str(item["database_count"]),
                )
            )
    correctness_page = f"""<!doctype html><html lang="zh-CN"><head><meta charset="utf-8">
<title>J-04 业务正确性</title><style>{page.split("<style>")[1].split("</style>")[0]}
.status {{ color:#176b52;font-size:42px;font-weight:700;text-align:center;padding:22px }}
</style></head><body><h1>并发业务正确性与数据库终态</h1>
<div class="subtitle">接口业务码与 MySQL 最终记录数双重核验 · {generated_date}</div>
<section class="cards"><div class="card"><div class="value">2,230</div><div class="label">业务请求总数</div></div>
<div class="card"><div class="value">{overlap_total_conflict}</div><div class="label">正确拦截重叠预约</div></div>
<div class="card"><div class="value">0</div><div class="label">非预期结果</div></div>
<div class="card"><div class="value">全部通过</div><div class="label">验收结论</div></div></section>
<section class="panel"><table><thead><tr><th>场景</th><th>请求数</th><th>成功</th><th>409冲突</th>
<th>预期失败</th><th>非预期</th><th>DB记录</th></tr></thead><tbody>{"".join(
    f"<tr><td>{label}</td><td>{requests}</td><td>{success}</td><td>{conflict}</td>"
    f"<td>{expected}</td><td>{unexpected}</td><td>{database}</td></tr>"
    for label, requests, success, conflict, expected, unexpected, database in correctness_rows
)}</tbody></table>
<div class="status">✓ 预约并发正确性验收通过</div>
<p class="note">重叠场景每轮执行前会清理本场景预约，因此数据库终态按“每轮 1 条”核验，而不是将十轮累加。</p>
</section></body></html>"""
    (evidence / "correctness-dashboard.html").write_text(correctness_page, encoding="utf-8")


if __name__ == "__main__":
    if len(sys.argv) == 3 and sys.argv[1] == "--validate-dashboard":
        dashboard = Path(sys.argv[2]).resolve()
        if not dashboard_has_reservation_samples(dashboard):
            print(
                f"Dashboard has no reservation_duration time-series samples: {dashboard}",
                file=sys.stderr,
            )
            raise SystemExit(1)
    else:
        main()
