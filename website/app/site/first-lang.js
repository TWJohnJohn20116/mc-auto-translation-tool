// 在畫面出現前執行的小段程式：決定訪客語言。
// 自己選過的優先，其次照瀏覽器的語言順序；都不是中文或英文就用英文。
// 頁面是以簡體中文輸出的，語言不同時先標上 data-swap 藏住文字，換好後由 runtime.js 移除；
// 萬一主程式沒載入，四秒後也會自動顯示。
export const LANG_STORAGE_KEY = "mcat-lang";

export const FIRST_LANG_SCRIPT = `(function(){
var known=["zh-CN","zh-TW","en"],root=document.documentElement,pick="";
try{pick=localStorage.getItem("${LANG_STORAGE_KEY}")||""}catch(e){}
if(known.indexOf(pick)<0){
pick="";
var list=navigator.languages&&navigator.languages.length?navigator.languages:[navigator.language||""];
for(var i=0;i<list.length&&!pick;i++){
var l=list[i];
if(/^zh\\b/i.test(l))pick=/hant|-(tw|hk|mo)\\b/i.test(l)&&!/hans/i.test(l)?"zh-TW":"zh-CN";
else if(/^en\\b/i.test(l))pick="en";
}
pick=pick||"en";
}
root.lang=pick;
if(pick!=="zh-CN"){
root.setAttribute("data-swap","");
setTimeout(function(){root.removeAttribute("data-swap")},4000);
}
})()`;
