package br.com.estoquefamiliar

import android.app.*
import android.os.Bundle
import android.content.*
import android.graphics.Color
import android.view.*
import android.widget.*
import com.google.android.gms.codescanner.GmsBarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

class MainActivity : Activity() {
 data class Item(var name:String,var unit:String,var target:Double,var stock:Double=0.0,var barcode:String="",var category:String="Alimentos")
 private val items=mutableListOf<Item>()
 private lateinit var root:LinearLayout
 private var month=Calendar.getInstance().get(Calendar.MONTH)
 private var year=Calendar.getInstance().get(Calendar.YEAR)
 private val months=listOf("Janeiro","Fevereiro","Março","Abril","Maio","Junho","Julho","Agosto","Setembro","Outubro","Novembro","Dezembro")
 private val initial=listOf(
 "Arroz|kg|5","Feijão|kg|3","Macarrão|kg|1.5","Óleo|L|2","Açúcar|kg|2","Sal|kg|1","Café|kg|1","Leite|L|12","Farinha de trigo|kg|1","Farinha de mandioca|kg|1","Molho de tomate|un|6","Frango|kg|5","Carne bovina|kg|4","Peixe|kg|2","Ovos|un|30","Batata|kg|3","Cebola|kg|2","Tomate|kg|3","Alho|kg|0.3","Verduras e legumes|kg|8","Frutas|kg|10","Pão|un|60","Manteiga|kg|0.5","Queijo|kg|1",
 "Detergente|un|4","Sabão em pó|kg|2","Amaciante|L|2","Água sanitária|L|2","Desinfetante|L|2","Limpador multiuso|un|1","Esponja|un|3","Sacos de lixo|un|30","Papel higiênico|un|16","Papel-toalha|un|2","Sabonete|un|6","Creme dental|un|3","Shampoo|un|1","Condicionador|un|1")
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);load();showHome()}
 private fun key()="inventory_${year}_${month}"
 private fun load(){items.clear();val s=getPreferences(0).getString(key(),null);if(s==null){initial.forEach { val a=it.split("|");items.add(Item(a[0],a[1],a[2].toDouble(),category=if(items.size>=24)"Limpeza e higiene" else "Alimentos")) };save()}else{val arr=JSONArray(s);for(i in 0 until arr.length()){val j=arr.getJSONObject(i);items.add(Item(j.getString("name"),j.getString("unit"),j.getDouble("target"),j.getDouble("stock"),j.optString("barcode"),j.optString("category","Alimentos")))}}}
 private fun save(){val arr=JSONArray();items.forEach{arr.put(JSONObject().put("name",it.name).put("unit",it.unit).put("target",it.target).put("stock",it.stock).put("barcode",it.barcode).put("category",it.category))};getPreferences(0).edit().putString(key(),arr.toString()).apply()}
 private fun button(t:String,action:()->Unit){val b=Button(this);b.text=t;b.setOnClickListener{action()};root.addView(b)}
 private fun text(t:String,size:Float=17f){val v=TextView(this);v.text=t;v.textSize=size;v.setTextColor(Color.rgb(25,55,53));v.setPadding(8,12,8,12);root.addView(v)}
 private fun page(title:String){val scroll=ScrollView(this);root=LinearLayout(this);root.orientation=LinearLayout.VERTICAL;root.setPadding(20,24,20,24);root.setBackgroundColor(Color.rgb(245,249,247));scroll.addView(root);setContentView(scroll);text(title,25f)}
 private fun changeMonth(delta:Int){month+=delta;if(month<0){month=11;year--};if(month>11){month=0;year++};load();showHome()}
 private fun showHome(){page("🛒 Estoque Familiar");text("${months[month]} de ${year}",22f);button("◀ Mês anterior"){changeMonth(-1)};button("Próximo mês ▶"){changeMonth(1)};text("${items.size} produtos cadastrados");button("📷 Iniciar verificação por código de barras"){scan()};button("📦 Conferir produtos manualmente"){showItems(false)};button("🛍 Lista do que comprar"){showItems(true)};button("➕ Acrescentar produto"){addItem()};text("Família: 3 pessoas • 1 almoço e 3 jantares por dia",14f)}
 private fun showItems(shopping:Boolean){page(if(shopping)"🛍 Compras — ${months[month]}" else "📦 Conferência — ${months[month]}");button("Voltar ao mês"){showHome()};if(!shopping)button("📷 Ler código de barras"){scan()};items.forEach { item->val missing=(item.target-item.stock).coerceAtLeast(0.0);if(!shopping||missing>0.0001){text("${item.name} — ${if(shopping)"Comprar: ${fmt(missing)}" else "Em casa: ${fmt(item.stock)} / Meta: ${fmt(item.target)}"} ${item.unit}");if(!shopping)button("Alterar quantidade: ${item.name}"){editStock(item)}} };if(shopping&&items.all{it.stock>=it.target})text("Nenhuma compra pendente!")}
 private fun fmt(d:Double)=if(d==d.toLong().toDouble())d.toLong().toString() else "%.2f".format(java.util.Locale.US,d)
 private fun editStock(item:Item){val input=EditText(this);input.inputType=8194;input.setText(fmt(item.stock));AlertDialog.Builder(this).setTitle("Quantidade em casa: ${item.name} (${item.unit})").setView(input).setPositiveButton("Salvar"){_,_->val v=input.text.toString().replace(",",".").toDoubleOrNull();if(v!=null&&v>=0){item.stock=v;save();showItems(false)}else toast("Quantidade inválida")}.setNegativeButton("Cancelar",null).show()}
 private fun addItem(){val layout=LinearLayout(this);layout.orientation=1;layout.setPadding(28,8,28,8);val name=EditText(this);name.hint="Nome do produto";layout.addView(name);val unit=EditText(this);unit.hint="Unidade (kg, L, un)";layout.addView(unit);val qty=EditText(this);qty.hint="Meta mensal";qty.inputType=8194;layout.addView(qty);AlertDialog.Builder(this).setTitle("Novo produto").setView(layout).setPositiveButton("Adicionar"){_,_->val q=qty.text.toString().replace(",",".").toDoubleOrNull();if(name.text.isNotBlank()&&q!=null&&q>=0){items.add(Item(name.text.toString(),unit.text.toString().ifBlank{"un"},q));save();showHome()}else toast("Preencha nome e meta")}.setNegativeButton("Cancelar",null).show()}
 private fun scan(){val scanner=GmsBarcodeScanning.getClient(this);scanner.startScan().addOnSuccessListener{barcode->val value=barcode.rawValue?:return@addOnSuccessListener;val item=items.find{it.barcode==value};if(item!=null){editStock(item)}else{val choices=items.map{it.name}.toTypedArray();AlertDialog.Builder(this).setTitle("Código ${value}").setItems(choices){_,index->items[index].barcode=value;save();editStock(items[index])}.setNegativeButton("Cancelar",null).show()}}.addOnFailureListener{toast("Não foi possível ler o código: ${it.message}")}}
 private fun toast(t:String)=Toast.makeText(this,t,Toast.LENGTH_LONG).show()
}