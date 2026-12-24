import {chromium} from 'playwright';
import assert from 'node:assert/strict';
import {randomUUID} from 'node:crypto';
process.loadEnvFile(process.env.QA_ENV_FILE||'../.env.seven');
const browser=await chromium.launch({channel:process.env.CHROME_CHANNEL||'chrome'});
const page=await browser.newPage({baseURL:process.env.WEB_URL||'http://127.0.0.1:3000'});
page.setDefaultTimeout(15000);
const errors=[];page.on('pageerror',e=>errors.push(e.message));page.on('dialog',d=>d.accept());
page.on('response',response=>{if(response.url().includes('/api/v1/')&&response.status()>=400)errors.push('API HTTP '+response.status()+' '+response.url());});
const click=name=>page.getByRole('button',{name,exact:true}).click();
const edit=()=>page.locator('form.panel');
const fill=(name,value)=>edit().locator('[name="'+name+'"]').fill(value);
const row=name=>page.getByRole('row').filter({hasText:name});
const suffix=randomUUID().slice(0,8),category='UI category '+suffix,title='UI book '+suffix,code='UI'+suffix.replaceAll('-','');
try{
 await page.goto('/login');
 await page.locator('[name=identifier]').fill(process.env.ADMIN_EMAIL);
 await page.locator('[name=password]').fill(process.env.ADMIN_PASSWORD);
 await click('Đăng nhập');await page.waitForURL(url=>url.pathname!='/login');
 await page.goto('/admin/categories');await click('Thêm mới');await fill('name',category);await click('Lưu thay đổi');
 await row(category).waitFor();await row(category).getByRole('button',{name:'Chỉnh sửa'}).click();
 await fill('name',category+' edited');await click('Lưu thay đổi');await row(category+' edited').waitFor();
 await row(category+' edited').getByRole('button',{name:'Xóa',exact:true}).click();await row(category).waitFor({state:'detached'});
 console.log('Admin category create/edit/delete UI OK');
 await page.goto('/admin/books');await click('Thêm mới');
 await fill('title',title);await fill('author','UI test');await fill('price','80000');await fill('listPrice','100000');await fill('stock','5');
 const categoryId=await edit().locator('[name=categoryId] option').evaluateAll(options=>options.find(o=>o.value)?.value);
 await edit().locator('[name=categoryId]').selectOption(categoryId);await edit().locator('[name=status]').selectOption('ACTIVE');
 await click('Lưu thay đổi');await row(title).waitFor();
 await row(title).getByRole('button',{name:'Chỉnh sửa'}).click();await fill('price','90000');await click('Lưu thay đổi');await row(title).waitFor();
 await page.goto('/admin/inventory');await page.locator('[name=q]').fill(title);await click('Tìm');await row(title).waitFor();
 await row(title).getByRole('button',{name:'Chỉnh sửa'}).click();await fill('stock','6');await click('Lưu thay đổi');await row(title).filter({hasText:'6 cuốn'}).waitFor();
 console.log('Admin book and inventory edit UI OK');
 await page.goto('/admin/promotions');await click('Thêm mới');
 await fill('code',code);await fill('name','UI promotion '+suffix);await edit().locator('[name=discountType]').selectOption('percent');await fill('amount','10');await fill('startsAt','2025-01-01T00:00');await fill('endsAt','2030-01-01T00:00');
 await click('Lưu thay đổi');await row('UI promotion '+suffix).waitFor();
 await page.locator('[name=state]').selectOption('EXHAUSTED');await click('Tìm');
 await page.getByText('Bộ lọc trạng thái không hợp lệ',{exact:true}).waitFor({state:'detached'});
 await page.getByRole('table').waitFor();
 await page.locator('[name=state]').selectOption('');await click('Tìm');
 await row('UI promotion '+suffix).getByRole('button',{name:'Xóa',exact:true}).click();await row('UI promotion '+suffix).waitFor({state:'detached'});
 for(const route of ['/admin/orders','/admin/users','/admin/statistics']){
  await page.goto(route);await page.getByRole('heading',{name:'Quản trị nhà sách'}).waitFor();await page.waitForLoadState('networkidle');
 }
 assert.deepEqual(errors,[]);
 console.log('Admin promotion filters, orders, accounts and statistics UI OK');
}finally{await browser.close();}
