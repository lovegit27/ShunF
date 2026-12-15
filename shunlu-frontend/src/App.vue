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
<style></style>
