import {chromium} from 'playwright';
import assert from 'node:assert/strict';
const browser=await chromium.launch({channel:process.env.CHROME_CHANNEL||'chrome'});
try{
 const page=await browser.newPage();
 const errors=[];page.on('pageerror',error=>errors.push(error.message));
 await page.goto((process.env.WEB_URL||'http://localhost:3000')+'/swagger-ui/index.html');
 await page.waitForFunction(()=>window.ui?.getSystem().specSelectors.specJson().get('paths')?.size>0,{},{timeout:90000});
 const spec=await page.evaluate(()=>window.ui.getSystem().specSelectors.specJson().toJS());
 const count=Object.values(spec.paths).reduce((n,p)=>n+Object.keys(p).filter(k=>['get','post','put','patch','delete'].includes(k)).length,0);
 assert.equal(count,56);
 assert(!Object.keys(spec.paths).some(p=>p.startsWith('/internal')));
 await page.locator('.opblock-tag').first().click();
 await page.locator('.opblock').first().waitFor();
 await page.getByRole('button',{name:/Authorize/}).first().click();
 await page.locator('.dialog-ux input').waitFor();
 assert.deepEqual(errors,[]);
 console.log('Unified Swagger for seven services OK. 56 operations and JWT authorization.');
}finally{await browser.close();}
