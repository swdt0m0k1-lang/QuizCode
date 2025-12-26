<%@ page contentType="text/html; charset=UTF-8"%>
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>NumberPicker 入力＋ホイール優先サンプル</title>
<style>
body { font-family: sans-serif; padding: 20px; }
.drum { width: 100px; height: 120px; overflow: hidden; border: 1px solid #ccc; border-radius: 6px; position: relative; margin-bottom: 10px; cursor: grab; }
.drum-inner { position: absolute; top: 0; width: 100%; transition: transform 0.2s; }
.drum-item { height: 40px; line-height: 40px; text-align: center; user-select: none; }
#selected-number { font-weight: bold; font-size: 1.2em; margin-top: 10px; }
input[type="number"] { width: 80px; font-size: 1em; margin-bottom: 10px; }
</style>
</head>
<body>

<h2>NumberPicker 入力＋ホイール優先</h2>

<input type="number" id="number-input" min="1" max="10" placeholder="入力優先">
<div class="drum" id="number-drum"></div>
<div id="selected-number">選択中: -</div>

<script>
const numbers = Array.from({length: 10}, (_, i) => i+1);
const drum = document.getElementById('number-drum');
const selected = document.getElementById('selected-number');
const input = document.getElementById('number-input');

let currentIndex = 0;

function updateDisplay(n){
    selected.textContent = '選択中: ' + n;
    // ドラムを入力値に合わせる
    const inner = drum.querySelector('.drum-inner');
    if(inner){
        const itemHeight = 40;
        inner.style.transform = `translateY(${-((n-1)+1)*itemHeight}px)`; // 擬似ループを考慮
    }
}

function initDrum(drumEl, items, onSelect){
    drumEl.innerHTML = '';
    const inner = document.createElement('div');
    inner.className = 'drum-inner';
    drumEl.appendChild(inner);

    const loopItems = [items[items.length-1], ...items, items[0]]; // 擬似ループ
    loopItems.forEach(i=>{
        const div = document.createElement('div');
        div.className='drum-item';
        div.textContent=i;
        inner.appendChild(div);
    });

    let index = 1; // 初期表示は1
    const itemHeight = 40;

    function update(){
        inner.style.transform = `translateY(${-index*itemHeight}px)`;
        const realIndex = (index-1 + items.length) % items.length;
        currentIndex = realIndex;
        onSelect(items[realIndex]);
    }

    // ホイール
    drumEl.addEventListener('wheel', e=>{
        e.preventDefault();
        if(input.value) return; // 入力優先
        index += e.deltaY > 0 ? 1:-1;
        if(index<0) index=loopItems.length-1;
        if(index>=loopItems.length) index=0;
        update();
    });

    // ドラッグ
    let startY=0, dragging=false;
    drumEl.addEventListener('mousedown', e=>{
        dragging=true;
        startY=e.clientY;
        drumEl.style.cursor='grabbing';
    });
    document.addEventListener('mousemove', e=>{
        if(!dragging) return;
        if(input.value) return; // 入力優先
        const dy=e.clientY-startY;
        if(dy>20){ index+=1; startY=e.clientY; update(); }
        if(dy<-20){ index-=1; startY=e.clientY; update(); }
    });
    document.addEventListener('mouseup', e=>{
        dragging=false;
        drumEl.style.cursor='grab';
    });

    update();
}

initDrum(drum, numbers, n=>{
    // 入力が空ならドラム値を表示
    if(!input.value) updateDisplay(n);
});

// 入力優先
input.addEventListener('input', ()=>{
    let val = parseInt(input.value);
    if(!val || val < 1 || val > 10) return;
    updateDisplay(val);
});
</script>

</body>
</html>
