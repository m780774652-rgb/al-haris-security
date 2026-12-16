const PHONE="967778724706";
const money=n=>new Intl.NumberFormat("ar-YE").format(n)+" ر.ي";
const grid=document.getElementById("menuGrid");
function whatsappUrl(message="مرحباً، أريد الاستفسار عن قائمة الطعام والطلب من بيت المضغوط."){return "https://wa.me/"+PHONE+"?text="+encodeURIComponent(message)}
function renderMenu(filter="all"){
 const items=(window.RESTAURANT_MENU||[]).filter(x=>x.available&&(filter==="all"||x.category===filter));
 grid.innerHTML=items.map(item=>'<article class="food-card"><div class="food-visual" aria-hidden="true"><span>'+(item.symbol||"✦")+'</span></div><div class="food-info"><h3>'+item.name+'</h3><p>'+item.description+'</p><div class="food-bottom"><span class="food-price">'+money(item.price)+'</span><a class="order-small" target="_blank" rel="noopener" href="'+whatsappUrl("مرحباً، أريد طلب: "+item.name)+'">اطلب الوجبة ↗</a></div></div></article>').join("");
}
document.querySelectorAll("[data-whatsapp]").forEach(a=>{a.href=whatsappUrl();a.target="_blank";a.rel="noopener"});
document.querySelectorAll(".filter").forEach(btn=>btn.addEventListener("click",()=>{document.querySelectorAll(".filter").forEach(b=>b.classList.remove("active"));btn.classList.add("active");renderMenu(btn.dataset.filter)}));
document.getElementById("year").textContent=new Date().getFullYear();renderMenu();