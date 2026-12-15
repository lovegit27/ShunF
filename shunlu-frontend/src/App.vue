<script setup lang="ts">
import { onLaunch, onShow, onHide } from "@dcloudio/uni-app";
import { connectPush } from "./stores/push";

onLaunch(() => {
  console.log("App Launch");
  connectPush();
});
onShow(() => {
  console.log("App Show");
  connectPush();
});
onHide(() => {
  console.log("App Hide");
});
</script>
<style>
page { background:#faf8f2; color:#29241f; font-family:system-ui,"PingFang SC","Microsoft YaHei",sans-serif; }
button::after { border:0; }
button { cursor:pointer; }
.page { max-width:720px; padding:18px 16px calc(32px + env(safe-area-inset-bottom)); margin:auto; box-sizing:border-box; overflow-wrap:anywhere; }
.page .card { box-shadow:0 4px 18px rgba(77,51,16,.045); border:1px solid #eee9df; }
.form-title { font-size:23px; font-weight:800; margin:6px 0 22px; }
.form-title::before { content:""; display:inline-block; width:7px; height:21px; border-radius:6px; background:#ffcb37; margin-right:9px; vertical-align:-2px; }
.label { display:block; font-weight:600; font-size:15px; margin:18px 0 8px; }
.field { font-size:16px; line-height:24px; padding:13px 14px; background:#faf9f6; border:1px solid #eae5dc; border-radius:13px; }
.field:focus-within { border-color:#e94716; }
.page .btn[disabled] { opacity:.6; }
</style>
