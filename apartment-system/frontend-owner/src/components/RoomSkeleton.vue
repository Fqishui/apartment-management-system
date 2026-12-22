<template>
  <div class="room-skeleton" aria-hidden="true">
    <div class="sk-cover"></div>
    <div class="sk-body">
      <div class="sk-line w55"></div>
      <div class="sk-stats">
        <div class="sk-line w80"></div>
        <div class="sk-line w80"></div>
        <div class="sk-line w80"></div>
      </div>
      <div class="sk-line w100"></div>
      <div class="sk-line w90"></div>
      <div class="sk-tags">
        <span class="sk-tag"></span>
        <span class="sk-tag"></span>
        <span class="sk-tag"></span>
      </div>
    </div>
  </div>
</template>

<style scoped>
.room-skeleton {
  overflow: hidden;
  border: 1px solid rgba(31, 45, 61, 0.06);
  border-radius: 16px;
  background: #fff;
}

.sk-cover,
.sk-line,
.sk-tag {
  background: linear-gradient(100deg, #f1f3f6 20%, #f8fafb 42%, #f1f3f6 64%);
  background-size: 320% 100%;
  animation: sk-shine 1.5s ease-in-out infinite;
}

.sk-cover {
  aspect-ratio: 16 / 10;
}

.sk-body {
  display: flex;
  flex-direction: column;
  gap: 11px;
  padding: 16px;
}

.sk-line {
  height: 12px;
  border-radius: 6px;
}

.w55 {
  width: 55%;
  height: 16px;
}

.w80 {
  width: 80%;
}

.w90 {
  width: 90%;
}

.w100 {
  width: 100%;
}

.sk-stats {
  display: flex;
  gap: 10px;
}

.sk-stats .sk-line {
  flex: 1;
}

.sk-tags {
  display: flex;
  gap: 6px;
}

.sk-tag {
  width: 58px;
  height: 20px;
  border-radius: 6px;
}

@keyframes sk-shine {
  0% {
    background-position: 120% 0;
  }

  100% {
    background-position: -20% 0;
  }
}
</style>
