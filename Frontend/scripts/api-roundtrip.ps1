$ErrorActionPreference = 'Stop'
$gw = 'http://localhost:8085'
$body = @{ email='seller@esprit.tn'; password='password123' } | ConvertTo-Json
$auth = Invoke-RestMethod -Uri "$gw/api/v1/auth/login" -Method Post -Body $body -ContentType 'application/json'
$H = @{ Authorization = "Bearer $($auth.accessToken)" }
$J = @{ 'Content-Type' = 'application/json' } + $H
function Call($method, $path, $payload) {
  $args = @{ Uri = "$gw$path"; Method = $method; Headers = $J; TimeoutSec = 30 }
  if ($payload -ne $null) { $args.Body = ($payload | ConvertTo-Json -Depth 6) }
  try { return Invoke-RestMethod @args }
  catch {
    $code = $_.Exception.Response.StatusCode.value__
    $reader = New-Object System.IO.StreamReader($_.Exception.Response.GetResponseStream())
    $text = $reader.ReadToEnd()
    throw "HTTP $code on $method $path :: $text"
  }
}
$results = @()
function Note($name, $ok, $detail) { $script:results += "{0,-46} {1} {2}" -f $name, ($(if ($ok) {'OK  '} else {'FAIL'})), $detail }

# --- store bootstrap
$store = (Call GET '/stores' $null) | Select-Object -First 1
if (-not $store) {
  $store = Call POST '/stores' @{ name = 'Boutique test verif'; description = 'verification'; imageUrl = $null }
  Note 'store create' $true "#$($store.id)"
} else { Note 'store list' $true "#$($store.id) $($store.name)" }

# --- category + product
$cat = Call POST "/stores/$($store.id)/categories" @{ name = 'Catégorie vérif'; description = 'temp' }
Note 'category create' ($null -ne $cat.id) "id=$($cat.id)"
$prod = Call POST "/stores/$($store.id)/products" @{ title = 'Produit vérif'; price = 42.5; categoryId = $cat.id; description = 'temp'; imageUrl = $null }
Note 'product create' ($null -ne $prod.productId) "id=$($prod.productId)"
$prod2 = Call PUT "/products/$($prod.productId)" @{ title = 'Produit vérif MAJ'; price = 45; status = 'ACTIVE'; categoryId = $cat.id; description = 'temp'; imageUrl = $null }
Note 'product update' ($prod2.title -eq 'Produit vérif MAJ') $prod2.title

# --- inventory
$inv = Call POST '/api/v1/inventory' @{ productId = $prod.productId; storeId = $store.id; sku = "SKU-VERIF-$($prod.productId)"; quantityAvailable = 10; minimumQuantity = 3; unitPrice = 42.5 }
Note 'inventory create' ($inv.quantityAvailable -eq 10) "id=$($inv.id)"
$adj = Call POST "/api/v1/stock/$($prod.productId)/adjust" @{ delta = 5; reason = 'verif entree'; referenceId = $null }
Note 'stock adjust' ($adj.newQuantity -eq 15) "new=$($adj.newQuantity)"
$put = Call PUT "/api/v1/stock/$($prod.productId)" @{ quantity = 8; minimumQuantity = 2; storeId = $store.id; unitPrice = 42.5; reason = 'verif exact' }
$after = Call GET "/api/v1/inventory/$($prod.productId)" $null
Note 'stock put' ($after.quantityAvailable -eq 8) "qty=$($after.quantityAvailable)"
$mov = Call GET "/api/v1/inventory/$($prod.productId)/movements" $null
Note 'inventory movements' ($mov.Count -ge 2) "count=$($mov.Count)"

# --- order + delivery
$order = Call POST '/api/v1/orders' @{
  storeId = $store.id
  customer = @{ name = 'Client Vérif'; email = 'verif@example.tn'; phone = '+216 00 000 000' }
  items = @(@{ productId = $prod.productId; productName = 'Produit vérif MAJ'; quantity = 2; unitPrice = 45 })
  delivery = @{ address = '1 rue de la Vérif'; city = 'Tunis'; country = 'Tunisie'; carrier = 'Aramex' }
  notes = 'commande de vérification'
}
Note 'order create' ($order.orderId -gt 0) "$($order.orderNumber) total=$($order.total)"
$s1 = Call PATCH "/api/v1/orders/$($order.orderId)/status" @{ status = 'CONFIRMED' }
Note 'order status' ($s1.status -eq 'CONFIRMED') $s1.status
$track = Call PATCH "/api/v1/deliveries/$($s1.delivery.id)/status" @{ status = 'IN_TRANSIT'; carrier = 'Aramex'; deliveryDate = $null }
Note 'delivery status' ($track.status -eq 'IN_TRANSIT') $track.status
$cancel = Call POST "/api/v1/orders/$($order.orderId)/cancel" $null
Note 'order cancel' ($cancel.status -eq 'CANCELLED') $cancel.status

# --- marketing chain
$camp = Call POST '/api/v1/campaigns' @{ storeId = $store.id; name = 'Campagne vérif'; channel = 'Instagram'; objective = 'verif'; budget = 100; startDate = '2026-12-01'; endDate = '2026-12-31'; status = 'DRAFT' }
Note 'campaign create' ($camp.id -gt 0) "id=$($camp.id)"
$upd = Call PUT "/api/v1/campaigns/$($camp.id)" @{ storeId = $store.id; name = 'Campagne vérif MAJ'; channel = 'Instagram'; objective = 'verif'; budget = 120; startDate = '2026-12-01'; endDate = '2026-12-31'; status = 'ACTIVE' }
Note 'campaign update' ($upd.name -eq 'Campagne vérif MAJ') $upd.status
$patched = Call PATCH "/api/v1/campaigns/$($camp.id)/status" @{ status = 'PAUSED' }
Note 'campaign status' ($patched.status -eq 'PAUSED') $patched.status

$content = Call POST "/api/v1/campaigns/$($camp.id)/contents" @{ title = 'Contenu vérif'; description = 'temp'; mediaUrl = 'https://example.com/a.jpg'; contentType = 'POST' }
Note 'content create' ($content.id -gt 0) "id=$($content.id)"

$accounts = Call GET '/api/v1/social-accounts' $null
$account = $accounts | Where-Object { $_.connected } | Select-Object -First 1
if (-not $account) {
  $account = Call POST '/api/v1/social-accounts' @{ storeId = $store.id; platform = 'INSTAGRAM'; accountName = 'Verif'; accountHandle = '@verif' }
  $null = Call PATCH "/api/v1/social-accounts/$($account.id)/connect" $null
  Note 'social account create+connect' $true "id=$($account.id)"
} else { Note 'social account reuse' $true "id=$($account.id)" }

$pub = Call POST '/api/v1/publications' @{ contentId = $content.id; socialAccountId = $account.id; scheduledDate = '2026-12-20T10:00:00'; caption = 'verif' }
Note 'publication create' ($pub.id -gt 0) "id=$($pub.id) $($pub.status)"
$pubUpd = Call PUT "/api/v1/publications/$($pub.id)" @{ scheduledDate = '2026-12-21T11:00:00'; socialAccountId = $account.id; caption = 'verif maj' }
Note 'publication update' ($null -ne $pubUpd.id) $pubUpd.scheduledDate
$pubPub = Call POST "/api/v1/publications/$($pub.id)/publish" $null
Note 'publication publish' ($pubPub.status -eq 'PUBLISHED') $pubPub.status
$metric = Call POST "/api/v1/publications/$($pub.id)/metrics" @{ reach = 1200; likes = 90; comments = 12; shares = 4 }
Note 'metric record' ($metric.reach -eq 1200) "id=$($metric.id)"
$perf = Call GET "/api/v1/campaigns/$($camp.id)/performance" $null
Note 'campaign performance' ($null -ne $perf.totalReach) "reach=$($perf.totalReach)"

# --- analytics reports
$report = Call POST '/reports' @{ type = 'SUMMARY'; period = 'MONTHLY' }
Note 'report accept' ($null -ne $report.reportId) "id=$($report.reportId) $($report.status)"
$detail = $null
for ($i = 0; $i -lt 12; $i++) {
  Start-Sleep -Milliseconds 700
  $detail = Call GET "/reports/$($report.reportId)" $null
  if ($detail.status -ne 'PROCESSING') { break }
}
Note 'report complete' ($detail.status -eq 'COMPLETED') "$($detail.status) $($detail.title)"

# --- ai
$chat = Call POST '/api/ai/chat' @{ conversationId = $null; userEmail = $auth.email; message = 'Trois noms pour une marque de céramique utilitaire'; promptType = 'GENERAL_CHAT' }
Note 'ai chat' ($null -ne $chat.conversationId) "conv=$($chat.conversationId) followups=$($chat.suggestedFollowUps.Count)"
$gen = Call POST '/api/ai/generate' @{ taskType = 'GENERATE_BRAND_NAMES'; topic = 'céramique utilitaire'; targetCountry = 'Tunisie'; tone = 'Professionnel'; additionalContext = @{ contexte = 'artisanal' } }
Note 'ai generate' ($gen.suggestions.Count -gt 0) "suggestions=$($gen.suggestions.Count)"
$null = Call DELETE "/api/ai/conversations/$($chat.conversationId)" $null
Note 'ai conversation delete' $true "id=$($chat.conversationId)"

# --- cleanup
$null = Call DELETE "/api/v1/publications/$($pub.id)" $null
$null = Call DELETE "/api/v1/contents/$($content.id)" $null
$null = Call DELETE "/api/v1/campaigns/$($camp.id)" $null
$null = Call DELETE "/api/v1/inventory/$($prod.productId)" $null -ErrorAction SilentlyContinue
$null = Call DELETE "/products/$($prod.productId)" $null
Note 'cleanup' $true 'temp entities removed'

$results
"`nFAILURES: " + (($results | Where-Object { $_ -match 'FAIL' }).Count)
