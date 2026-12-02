# ==============================================================================
# NookBook E2E Automated Test Script
# ==============================================================================

param (
    [string]$BaseUrl = "http://localhost:8088/api"
)

$ErrorActionPreference = "Stop"

function Assert-Condition($condition, $message) {
    if (-not $condition) {
        Write-Error "TEST FAILED: $message"
        exit 1
    }
    Write-Host "  [OK] $message" -ForegroundColor Green
}

Write-Host "`n========================================================" -ForegroundColor Cyan
Write-Host "   NookBook End-to-End API Automated Verification Script" -ForegroundColor Cyan
Write-Host "   Target: $BaseUrl" -ForegroundColor Cyan
Write-Host "========================================================`n" -ForegroundColor Cyan

$timestamp = [DateTimeOffset]::UtcNow.ToUnixTimeSeconds()
$testEmail = "e2e_user_$timestamp@bookapp.com"
$testPassword = "password123"

# 1. Register new user
Write-Host "1. Dang ky tai khoan khach hang moi ($testEmail)..." -ForegroundColor Yellow
$regBody = @{
    email = $testEmail
    password = $testPassword
    repeatPassword = $testPassword
    firstName = "Hai"
    lastName = "Dang"
} | ConvertTo-Json

$regResp = Invoke-RestMethod -Uri "$BaseUrl/auth/registration" -Method Post -ContentType "application/json" -Body $regBody
Assert-Condition ($regResp.id -gt 0) "Dang ky thanh cong, userId=$($regResp.id)"

# 2. Login user
Write-Host "`n2. Dang nhap khach hang de lay JWT token..." -ForegroundColor Yellow
$loginBody = @{
    email = $testEmail
    password = $testPassword
} | ConvertTo-Json

$loginResp = Invoke-RestMethod -Uri "$BaseUrl/auth/login" -Method Post -ContentType "application/json" -Body $loginBody
$userToken = $loginResp.token
Assert-Condition ($userToken -and $userToken.Length -gt 20) "Dang nhap thanh cong, nhan token hop le"
Assert-Condition ($loginResp.roles -contains "USER") "Khach hang co quyen USER"

$userHeaders = @{
    Authorization = "Bearer $userToken"
    "Content-Type" = "application/json"
}

# 3. View Home Page Catalog (PermitAll endpoints)
Write-Host "`n3. Kiem tra API trang chu (Sach moi va Goi y)..." -ForegroundColor Yellow
$newArrivals = Invoke-RestMethod -Uri "$BaseUrl/books/new-arrivals" -Method Get
Assert-Condition ($newArrivals.Count -ge 1) "Lay danh sach sach moi ve thanh cong ($($newArrivals.Count) cuon)"

$recommended = Invoke-RestMethod -Uri "$BaseUrl/books/recommended" -Method Get
Assert-Condition ($recommended.Count -ge 1) "Lay danh sach sach goi y thanh cong ($($recommended.Count) cuon)"

# 4. Search books with parameter 'q'
Write-Host "`n4. Tim kiem sach voi tu khoa chung 'q'..." -ForegroundColor Yellow
$searchResp = Invoke-RestMethod -Uri "$BaseUrl/books/search?q=Nha" -Method Get
Assert-Condition ($searchResp.content.Count -ge 1) "Tim thay $($searchResp.content.Count) sach chua tu khoa 'Nha'"
$targetBook = $searchResp.content[0]
$bookId = $targetBook.id
Write-Host "     Sach muc tieu: ID=$bookId, Title='$($targetBook.title)', Price=$($targetBook.price), Stock=$($targetBook.stock)"

# 5. Add book to shopping cart
Write-Host "`n5. Them sach vao gio hang..." -ForegroundColor Yellow
$cartAddBody = @{
    bookId = $bookId
    quantity = 2
} | ConvertTo-Json

$cartResp = Invoke-RestMethod -Uri "$BaseUrl/cart" -Method Post -Headers $userHeaders -Body $cartAddBody
Assert-Condition ($cartResp.cartItems.Count -ge 1) "Them sach vao gio hang thanh cong ($($cartResp.cartItems.Count) muc)"

# 6. View shopping cart
Write-Host "`n6. Xem gio hang va kiem tra tinh toan chi tiet..." -ForegroundColor Yellow
$cartGet = Invoke-RestMethod -Uri "$BaseUrl/cart" -Method Get -Headers $userHeaders
$cartItem = $cartGet.cartItems[0]
Assert-Condition ($cartItem.bookId -eq $bookId) "Muc gio hang khop bookId"
Assert-Condition ($cartItem.quantity -eq 2) "So luong khop (2 cuon)"
Assert-Condition ($cartItem.price -gt 0) "CartItem co gia goc ($($cartItem.price))"
Assert-Condition ($cartItem.lineTotal -eq ($cartItem.price * 2)) "Thanh tien lineTotal chinh xac ($($cartItem.lineTotal))"
Assert-Condition ($cartGet.totalPrice -ge $cartItem.lineTotal) "Tong tien gio hang chinh xac ($($cartGet.totalPrice))"

# 7. Checkout / Place order
Write-Host "`n7. Tien hanh Dat hang (Checkout)..." -ForegroundColor Yellow
$orderBody = @{
    shippingAddress = "72 Le Thanh Ton, Quan 1, TP.HCM"
    receiverName = "Hai Dang"
    phone = "0988776655"
    paymentMethod = "COD"
    note = "Giao gio hanh chinh"
} | ConvertTo-Json

$orderResp = Invoke-RestMethod -Uri "$BaseUrl/orders" -Method Post -Headers $userHeaders -Body $orderBody
$orderId = $orderResp.id
Assert-Condition ($orderId -gt 0) "Dat don hang thanh cong, Order #$orderId"
Assert-Condition ($orderResp.status -eq "PROCESSING") "Trang thai don hang moi la PROCESSING"
Assert-Condition ($orderResp.shippingFee -eq 25000 -or $orderResp.shippingFee -eq 0) "Phi ship tinh dung ($($orderResp.shippingFee))"

# 8. Admin login
Write-Host "`n8. Dang nhap Quan tri vien (admin@bookapp.com)..." -ForegroundColor Yellow
$adminLoginBody = @{
    email = "admin@bookapp.com"
    password = "password"
} | ConvertTo-Json

$adminLoginResp = Invoke-RestMethod -Uri "$BaseUrl/auth/login" -Method Post -ContentType "application/json" -Body $adminLoginBody
$adminToken = $adminLoginResp.token
Assert-Condition ($adminLoginResp.roles -contains "ADMIN") "Tai khoan co quyen ADMIN"

$adminHeaders = @{
    Authorization = "Bearer $adminToken"
    "Content-Type" = "application/json"
}

# 9. Admin view orders
Write-Host "`n9. Admin kiem tra danh sach don hang quan tri (/orders/admin)..." -ForegroundColor Yellow
$adminOrders = Invoke-RestMethod -Uri "$BaseUrl/orders/admin?status=PROCESSING" -Method Get -Headers $adminHeaders
Assert-Condition ($adminOrders.content.Count -ge 1) "Tim thay cac don PROCESSING trong trang quan tri"

# 10. Admin view stats
Write-Host "`n10. Admin xem so lieu thong ke tong quan (/admin/stats)..." -ForegroundColor Yellow
$adminStats = Invoke-RestMethod -Uri "$BaseUrl/admin/stats" -Method Get -Headers $adminHeaders
Assert-Condition ($adminStats.bookCount -ge 30) "Thong ke so luong sach chinh xac: $($adminStats.bookCount)"
Assert-Condition ($adminStats.ordersByStatus.PROCESSING -ge 1) "Thong ke don PROCESSING: $($adminStats.ordersByStatus.PROCESSING)"

# 11. Admin update order status to SHIPPED
Write-Host "`n11. Admin cap nhat trang thai don #$orderId -> SHIPPED..." -ForegroundColor Yellow
$updateOrderBody = @{
    status = "SHIPPED"
} | ConvertTo-Json

$updatedOrder = Invoke-RestMethod -Uri "$BaseUrl/orders/$orderId" -Method Patch -Headers $adminHeaders -Body $updateOrderBody
Assert-Condition ($updatedOrder.status -eq "SHIPPED") "Don hang da chuyen sang trang thai SHIPPED"

# 12. Customer check notifications
Write-Host "`n12. Khach hang kiem tra thong bao engagement (/notifications)..." -ForegroundColor Yellow
$notifications = Invoke-RestMethod -Uri "$BaseUrl/notifications" -Method Get -Headers $userHeaders
Assert-Condition ($notifications.Count -ge 2) "Khach hang nhan du 2 thong bao (Tao don va Don dang giao)"
Write-Host "     Thong bao moi nhat: '$($notifications[0].title)' - $($notifications[0].content)"

# 13. Create another order and test cancel
Write-Host "`n13. Tao don hang thu 2 de kiem tra tinh nang Huy don hang (Cancel)..." -ForegroundColor Yellow
$null = Invoke-RestMethod -Uri "$BaseUrl/cart" -Method Post -Headers $userHeaders -Body $cartAddBody
$order2 = Invoke-RestMethod -Uri "$BaseUrl/orders" -Method Post -Headers $userHeaders -Body $orderBody
$order2Id = $order2.id
Assert-Condition ($order2.status -eq "PROCESSING") "Don #$order2Id da tao voi trang thai PROCESSING"

$cancelResp = Invoke-RestMethod -Uri "$BaseUrl/orders/$order2Id/cancel" -Method Post -Headers $userHeaders
Assert-Condition ($cancelResp.status -eq "CANCELLED") "Huy don hang thanh cong, trang thai chuyen thanh CANCELLED"

Write-Host "`n========================================================" -ForegroundColor Green
Write-Host "   TAT CA 13 KICH BAN KIEM THU E2E DA HOAN TAT THANH CONG!" -ForegroundColor Green
Write-Host "========================================================`n" -ForegroundColor Green
