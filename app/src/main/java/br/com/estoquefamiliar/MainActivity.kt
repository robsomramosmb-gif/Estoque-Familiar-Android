package br.com.estoquefamiliar

import android.app.*
import android.os.Bundle
import android.content.*
import android.graphics.Color
import android.graphics.Typeface
import android.view.*
import android.widget.*
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import org.json.JSONArray
import org.json.JSONObject
import java.net.URL
import java.util.Calendar
import java.util.Locale
import kotlin.concurrent.thread

class MainActivity : Activity() {
 data class Product(val id:String,var name:String,var unit:String,var target:Double,var barcode:String="",var category:String="Alimentos",var expiry:String="")
 private val products=mutableListOf<Product>()
 private var month=Calendar.getInstance().get(Calendar.MONTH)
 private var year=Calendar.getInstance().get(Calendar.YEAR)
 private val months=listOf("Janeiro","Fevereiro","Março","Abril","Maio","Junho","Julho","Agosto","Setembro","Outubro","Novembro","Dezembro")
 private val prefs by lazy { getSharedPreferences("estoque_familiar",MODE_PRIVATE) }
 private lateinit var body:LinearLayout
 private val green=Color.rgb(16,109,86)
 private val dark=Color.rgb(28,48,43)
 private val pale=Color.rgb(242,248,245)
 private val seed=listOf("Arroz|kg|5","Feijão|kg|3","Macarrão|kg|1.5","Óleo|L|2","Açúcar|kg|2","Sal|kg|1","Café|kg|1","Leite|L|12","Farinha de trigo|kg|1","Farinha de mandioca|kg|1","Molho de tomate|un|6","Frango|kg|5","Carne bovina|kg|4","Peixe|kg|2","Ovos|un|30","Batata|kg|3","Cebola|kg|2","Tomate|kg|3","Alho|kg|0.3","Verduras e legumes|kg|8","Frutas|kg|10","Pão|un|60","Manteiga|kg|0.5","Queijo|kg|1","Detergente|un|4","Sabão em pó|kg|2","Amaciante|L|2","Água sanitária|L|2","Desinfetante|L|2","Limpador multiuso|un|1","Esponja|un|3","Sacos de lixo|un|30","Papel higiênico|un|16","Papel-toalha|un|2","Sabonete|un|6","Creme dental|un|3","Shampoo|un|1","Condicionador|un|1")
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);load();home()}
 private fun period(y:Int=year,m:Int=month)="$y-${m+1}"
 private fun stateKey(y:Int=year,m:Int=month)="month_${period(y,m)}"
 private fun state(y:Int=year,m:Int=month):JSONObject=try{JSONObject(prefs.getString(stateKey(y,m),"{}")?:"{}")}catch(e:Exception){JSONObject()}
 private fun saveState(s:JSONObject){prefs.edit().putString(stateKey(),s.toString()).apply()}
 private fun rec(p:Product)=state().optJSONObject(p.id)?:JSONObject()
 private fun field(p:Product,key:String):Double=rec(p).optDouble(key,0.0)
 private fun setField(p:Product,key:String,value:Double){val s=state();val r=s.optJSONObject(p.id)?:JSONObject();r.put(key,value);s.put(p.id,r);saveState(s)}
 private fun previous():Pair<Int,Int> = if(month==0) Pair(year-1,11) else Pair(year,month-1)
 private fun opening(p:Product):Double{val (y,m)=previous();val prior=state(y,m).optJSONObject(p.id)?:return 0.0;return if(prior.has("remaining"))prior.optDouble("remaining",0.0) else 0.0}
 private fun available(p:Product)=opening(p)+field(p,"bought")
 private fun remaining(p:Product)=if(rec(p).has("remaining"))field(p,"remaining") else available(p)
 private fun toBuy(p:Product)=(p.target-opening(p)).coerceAtLeast(0.0)
 private fun fmt(n:Double)=if(n==n.toLong().toDouble())n.toLong().toString() else String.format(Locale("pt","BR"),"%.2f",n)
 private fun load(){products.clear();val s=prefs.getString("catalog",null);if(s==null){seed.forEachIndexed{idx,v->val a=v.split("|");products.add(Product("p$idx",a[0],a[1],a[2].toDouble(),category=if(idx<24)"Alimentos" else "Limpeza e higiene"))};saveCatalog()}else{val a=JSONArray(s);for(i in 0 until a.length()){val j=a.getJSONObject(i);products.add(Product(j.getString("id"),j.getString("name"),j.getString("unit"),j.getDouble("target"),j.optString("barcode"),j.optString("category","Alimentos"),j.optString("expiry")))}}}
 private fun saveCatalog(){val a=JSONArray();products.forEach{a.put(JSONObject().put("id",it.id).put("name",it.name).put("unit",it.unit).put("target",it.target).put("barcode",it.barcode).put("category",it.category).put("expiry",it.expiry))};prefs.edit().putString("catalog",a.toString()).apply()}
 private val white=Color.WHITE
 private val muted=Color.rgb(105,121,115)
 private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
 private fun shape(color:Int,radius:Int=16):android.graphics.drawable.GradientDrawable=android.graphics.drawable.GradientDrawable().apply{setColor(color);cornerRadius=dp(radius).toFloat()}
 private fun textView(t:String,size:Float=16f,bold:Boolean=false,color:Int=dark):TextView=TextView(this).apply{text=t;textSize=size;setTextColor(color);if(bold)setTypeface(null,Typeface.BOLD);gravity=Gravity.CENTER_VERTICAL}
 private fun label(t:String,size:Float=16f,bold:Boolean=false){val v=textView(t,size,bold);v.setPadding(dp(2),dp(9),dp(2),dp(9));body.addView(v)}
 private fun btn(t:String,click:()->Unit){val b=TextView(this).apply{text=t;textSize=15f;setTextColor(green);gravity=Gravity.CENTER_VERTICAL;setPadding(dp(17),dp(15),dp(12),dp(15));background=shape(white,14);setOnClickListener{click()}};body.addView(b,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(9)})}
 private fun page(title:String){val sc=ScrollView(this);sc.isFillViewport=true;body=LinearLayout(this);body.orientation=1;body.setPadding(dp(18),dp(20),dp(18),dp(34));body.setBackgroundColor(pale);sc.addView(body);setContentView(sc);label(title,24f,true)}
 private fun nav(){btn("⌂  Início"){home()};btn("🛒  Lista de compras"){shopping()};btn("▦  Produtos"){catalog()}}
 private fun move(n:Int){month+=n;if(month<0){month=11;year--};if(month>11){month=0;year++};home()}
 private fun home(){
  val sc=ScrollView(this).apply{isFillViewport=true}
  body=LinearLayout(this).apply{orientation=1;setPadding(dp(18),dp(24),dp(18),dp(32));setBackgroundColor(pale)}
  sc.addView(body);setContentView(sc)
  val brand=textView("ESTOQUE FAMILIAR",13f,true,green).apply{letterSpacing=0.12f}
  body.addView(brand)
  body.addView(textView("Sua casa organizada.",25f,true).apply{setPadding(0,dp(7),0,dp(20))})
  val periodRow=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL;background=shape(white);setPadding(dp(10),dp(7),dp(10),dp(7))}
  fun arrow(symbol:String,action:()->Unit)=textView(symbol,24f,true,green).apply{gravity=Gravity.CENTER;layoutParams=LinearLayout.LayoutParams(dp(44),dp(44));setOnClickListener{action()}}
  periodRow.addView(arrow("‹"){move(-1)})
  periodRow.addView(textView("${months[month]} de $year",18f,true).apply{gravity=Gravity.CENTER;layoutParams=LinearLayout.LayoutParams(0,dp(44),1f)})
  periodRow.addView(arrow("›"){move(1)})
  body.addView(periodRow)
  val pending=products.count{!rec(it).has("remaining")}
  val totalBuy=products.count{toBuy(it)>0}
  val stats=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;setPadding(0,dp(16),0,dp(12))}
  fun stat(number:String,caption:String):LinearLayout{
   val card=LinearLayout(this).apply{orientation=1;background=shape(white);setPadding(dp(13),dp(15),dp(8),dp(15))}
   card.addView(textView(number,26f,true,green))
   card.addView(textView(caption,12f,false,muted).apply{setPadding(0,dp(4),0,0)})
   return card
  }
  listOf(("${products.size}" to "Produtos"),("$pending" to "A conferir"),("$totalBuy" to "Para comprar")).forEachIndexed{index,pair->stats.addView(stat(pair.first,pair.second),LinearLayout.LayoutParams(0,-2,1f).apply{if(index<2)rightMargin=dp(8)})}
  body.addView(stats)
  body.addView(textView("O que deseja fazer?",19f,true).apply{setPadding(0,dp(11),0,dp(12))})
  fun action(icon:String,title:String,subtitle:String,primary:Boolean=false,click:()->Unit){
   val card=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL;background=shape(if(primary)green else white);setPadding(dp(16),dp(15),dp(12),dp(15));setOnClickListener{click()}}
   card.addView(textView(icon,25f).apply{gravity=Gravity.CENTER;layoutParams=LinearLayout.LayoutParams(dp(42),dp(48))})
   val copy=LinearLayout(this).apply{orientation=1;setPadding(dp(9),0,0,0)}
   copy.addView(textView(title,16f,true,if(primary)white else dark))
   copy.addView(textView(subtitle,12f,false,if(primary)Color.rgb(215,239,228) else muted).apply{setPadding(0,dp(4),0,0)})
   card.addView(copy,LinearLayout.LayoutParams(0,-2,1f))
   card.addView(textView("›",24f,false,if(primary)white else muted))
   body.addView(card,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(10)})
  }
  action("✓","Conferir estoque","$pending produtos aguardando conferência",true){checklist()}
  action("🛒","Lista de compras","Veja o que precisa comprar"){shopping()}
  body.addView(textView("Gerenciar",19f,true).apply{setPadding(0,dp(15),0,dp(12))})
  action("▦","Meus produtos","Consulte e edite o catálogo"){catalog()}
  action("▥","Ler código de barras","Cadastre um produto pela câmera"){scan()}
  action("+","Adicionar produto","Inclua um item no estoque"){editProduct(null)}
  body.addView(textView("Mais opções",19f,true).apply{setPadding(0,dp(15),0,dp(12))})
  action("▤","Histórico de gastos","Consulte os meses anteriores"){history()}
  action("↗","Compartilhar lista","Envie suas compras"){shareList()}
  action("↓","Exportar backup","Salve uma cópia dos dados"){backup()}
  action("↑","Importar backup","Restaurar dados salvos"){importBackup()}
 }
 private fun checklist(){page("Sobras — ${months[month]}");nav();label("Informe o estoque físico restante. Ele será transferido para o mês seguinte quando você o abrir.");products.forEach{p->btn("${p.name}  •  ${if(rec(p).has("remaining"))fmt(remaining(p))+" "+p.unit else "Pendente"}"){number("Sobrou de ${p.name} (${p.unit})",remaining(p)){setField(p,"remaining",it);checklist()}}}}
 private fun shopping(){page("Compras — ${months[month]}");nav();val previousPending=products.count{p->val (y,m)=previous();!((state(y,m).optJSONObject(p.id)?:JSONObject()).has("remaining"))};if(previousPending>0)label("⚠ $previousPending produtos sem conferência no mês anterior. As compras podem estar superestimadas.",14f,true);var total=0.0;products.forEach{p->val q=toBuy(p);val bought=field(p,"bought");val price=field(p,"price");total+=bought*price;if(q>0||bought>0){label("${p.name} • Comprar ${fmt(q)} ${p.unit} • Comprado ${fmt(bought)} ${p.unit}",16f,true);btn("Registrar compra / preço"){purchase(p)}}};label("Total registrado: R$ ${fmt(total)}",20f,true);btn("Compartilhar lista"){shareList()}}
 private fun purchase(p:Product){val box=LinearLayout(this);box.orientation=1;box.setPadding(20,5,20,5);val qty=EditText(this);qty.hint="Quantidade comprada (${p.unit})";qty.inputType=8194;qty.setText(fmt(field(p,"bought")));box.addView(qty);val price=EditText(this);price.hint="Preço por unidade";price.inputType=8194;price.setText(fmt(field(p,"price")));box.addView(price);AlertDialog.Builder(this).setTitle(p.name).setView(box).setPositiveButton("Salvar"){_,_->val q=parse(qty.text.toString());val v=parse(price.text.toString());if(q!=null&&v!=null&&q>=0&&v>=0){setField(p,"bought",q);setField(p,"price",v);shopping()}else toast("Valores inválidos")}.setNegativeButton("Cancelar",null).show()}
 private fun catalog(){page("Meus produtos");nav();btn("＋ Cadastrar produto"){editProduct(null)};btn("▥ Identificar por código de barras"){scan()};products.sortedBy{it.name}.forEach{p->btn("${p.name} • Meta ${fmt(p.target)} ${p.unit} ${if(p.barcode.isNotEmpty())"• código salvo" else ""}"){editProduct(p)}}}
 private fun editProduct(p:Product?,barcode:String="",suggestedName:String=""){val box=LinearLayout(this);box.orientation=1;box.setPadding(22,6,22,6);fun input(h:String,v:String):EditText{val e=EditText(this);e.hint=h;e.setSingleLine();e.setText(v);box.addView(e);return e};val name=input("Nome",p?.name?:suggestedName);val unit=input("Unidade (kg, L, un)",p?.unit?:"un");val target=input("Meta mensal",p?.let{fmt(it.target)}?:"1");target.inputType=8194;val code=input("Código de barras",p?.barcode?:barcode);val category=input("Categoria",p?.category?:"Alimentos");val expiry=input("Validade (DD/MM/AAAA), opcional",p?.expiry?:"");AlertDialog.Builder(this).setTitle(if(p==null)"Cadastrar produto" else "Editar produto").setView(box).setPositiveButton("Salvar"){_,_->val t=parse(target.text.toString());if(name.text.isNotBlank()&&t!=null&&t>=0){if(p==null)products.add(Product("p"+System.currentTimeMillis(),name.text.toString(),unit.text.toString().ifBlank{"un"},t,code.text.toString(),category.text.toString(),expiry.text.toString()))else{p.name=name.text.toString();p.unit=unit.text.toString();p.target=t;p.barcode=code.text.toString();p.category=category.text.toString();p.expiry=expiry.text.toString()};saveCatalog();catalog()}else toast("Informe nome e meta válida")}.setNegativeButton("Cancelar",null).show()}
 private fun parse(s:String)=s.trim().replace(",",".").toDoubleOrNull()
 private fun scan(){GmsBarcodeScanning.getClient(this).startScan().addOnSuccessListener{b->val code=b.rawValue?:return@addOnSuccessListener;val p=products.find{it.barcode==code};if(p!=null){AlertDialog.Builder(this).setTitle(p.name).setMessage("Produto já cadastrado. Deseja editar?").setPositiveButton("Editar"){_,_->editProduct(p)}.setNegativeButton("Fechar",null).show()}else lookup(code)}.addOnFailureListener{toast("Leitura indisponível: ${it.message}")}}
 private fun lookup(code:String){toast("Consultando produto...");thread{var name="";try{val c=URL("https://world.openfoodfacts.org/api/v2/product/$code.json?fields=product_name,brands,quantity").openConnection();c.connectTimeout=6000;c.readTimeout=6000;val j=JSONObject(c.getInputStream().bufferedReader().use{it.readText()});if(j.optInt("status")==1){val p=j.getJSONObject("product");name=p.optString("product_name").ifBlank{p.optString("brands")}}}catch(_:Exception){};runOnUiThread{if(name.isNotBlank()){val found=name;AlertDialog.Builder(this).setTitle("Produto encontrado").setMessage("$found\nCódigo: $code").setPositiveButton("Cadastrar"){_,_->editProduct(null,code,found)}.setNegativeButton("Cancelar",null).show()}else{AlertDialog.Builder(this).setTitle("Produto não encontrado").setMessage("Código $code. Cadastre manualmente uma vez.").setPositiveButton("Cadastrar"){_,_->editProduct(null,code)}.setNegativeButton("Cancelar",null).show()}}}}
 private fun history(){page("Histórico de gastos");nav();for(y in year-1..year){for(m in 0..11){val s=state(y,m);var total=0.0;products.forEach{p->val r=s.optJSONObject(p.id);if(r!=null)total+=r.optDouble("bought")*r.optDouble("price")};if(s.length()>0)label("${months[m]} $y — R$ ${fmt(total)}")}}}
 private fun listText():String{val b=StringBuilder("Estoque Familiar — ${months[month]} $year\n");products.forEach{val q=toBuy(it);if(q>0)b.append("${it.name}: ${fmt(q)} ${it.unit}\n")};return b.toString()}
 private fun shareList(){val i=Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,listText());startActivity(Intent.createChooser(i,"Compartilhar lista"))}
 private fun backup(){val data=JSONObject();data.put("catalog",JSONArray(prefs.getString("catalog","[]")));val s=JSONObject();prefs.all.forEach{(k,v)->if(k.startsWith("month_")&&v is String)s.put(k,JSONObject(v))};data.put("months",s);startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,data.toString(2)),"Salvar backup JSON"))}
 private fun importBackup(){AlertDialog.Builder(this).setTitle("Importação de backup").setMessage("A importação automática de arquivo ainda não está disponível nesta versão. O backup pode ser exportado como JSON.").setPositiveButton("OK",null).show()}
 private fun number(title:String,value:Double,done:(Double)->Unit){val e=EditText(this);e.inputType=8194;e.setText(fmt(value));AlertDialog.Builder(this).setTitle(title).setView(e).setPositiveButton("Salvar"){_,_->val n=parse(e.text.toString());if(n!=null&&n>=0)done(n)else toast("Quantidade inválida")}.setNegativeButton("Cancelar",null).show()}
 private fun toast(s:String){Toast.makeText(this,s,Toast.LENGTH_LONG).show()}
}