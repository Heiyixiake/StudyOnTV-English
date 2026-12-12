export type CheckLevel='ok'|'warn'|'unknown';

export interface KeepAliveCheck{
 id:string;
 title:string;
 level:CheckLevel;
 detail:string;
}

export interface KeepAliveSummary{
 level:CheckLevel;
 text:string;
 problems:number;
 pending:number;
}

export interface DebugStatus{
 usb:boolean;
 developer:boolean;
}

const VIA:Record<string,string>={boot:'Boot broadcast',accessibility:'Accessibility service',job:'Scheduled job',update:'App update',app:'App opened manually'};

function item(id:string,title:string,level:CheckLevel,detail:string):KeepAliveCheck{return{id,title,level,detail};}

function startedText(a:any):string{
 const via=VIA[a?.via]||a?.via||'';
 const seconds=Number(a?.startedAfterSeconds);
 const when=Number.isFinite(seconds)&&seconds>=0?(seconds<60?`${seconds} s`:`${Math.round(seconds/60)} min`):'';
 if(when)return `Started ${when} after boot${via?` (${via})`:''}`;
 return via?`Started by ${via}`:'Started after boot';
}

export function keepAliveChecks(device:any):KeepAliveCheck[]{
 if(!device)return[];
 const monitor=device.monitor||{},keepalive=device.keepalive||{},autostart=device.autostart||{};
 const tv=device.flavor==='tv';
 const checks:KeepAliveCheck[]=[];

 const lastTick=Number(monitor.lastTickSeconds);
 if(!monitor.service){
  checks.push(item('service','Control service','warn','The service is not running. Reopen the app; if it keeps dropping, follow the brand-specific steps below to allow autostart and background running.'));
 }else if(Number.isFinite(lastTick)&&lastTick>10){
  checks.push(item('service','Control service','warn',`The service is running but its heartbeat has been silent for ${lastTick} s, so the system may have frozen it. Reopen the app or restart the device.`));
 }else{
  checks.push(item('service','Control service','ok',Number.isFinite(lastTick)&&lastTick>=0?`Running, last checked ${lastTick} s ago`:'Running'));
 }

 checks.push(item('overlay','Overlay',monitor.overlay?'ok':'warn',
  monitor.overlay?'Can show study reminders':'No overlay permission, so the study page may not appear when time is up'));

 if(monitor.usage){
  checks.push(item('usage','Usage access','ok','Can track time spent in other apps'));
 }else if(monitor.accessibility){
  checks.push(item('usage','Usage access','ok','Usage access is off; the accessibility service is used instead'));
 }else{
  checks.push(item('usage','Usage access','warn','Neither usage access nor accessibility is available, so time in other apps cannot be tracked accurately'));
 }

 if(monitor.accessibility){
  checks.push(item('accessibility','Accessibility service','ok','Connected; responds promptly when apps switch'));
 }else if(monitor.accessibilityEnabled){
  checks.push(item('accessibility','Accessibility service','unknown','Enabled in system settings; waiting for the service to connect'));
 }else if(tv){
  // #141：小米等电视的设置里根本没有无障碍入口，报「需要处理」家长也无从下手
  checks.push(item('accessibility','Accessibility service','unknown','Off. Many TVs have no accessibility entry; overlay plus usage access can already track time. To restore it automatically after the system revokes it, see "Accessibility self-heal" below'));
 }else{
  checks.push(item('accessibility','Accessibility service','warn','Off. It is the most reliable way to bring the app back; enable it in system settings'));
 }

 // #222 / #219：电视无障碍自愈依赖 ADB 一次性授权的 WRITE_SECURE_SETTINGS；未授权或被固件拒写时家长要能看出来
 // 手机/平板可直接进系统设置开关无障碍，不展示面向电视包名的 ADB 命令
 if(tv&&!monitor.accessibility){
  const selfHeal=!!keepalive.writeSecureSettings;
  const denied=!!keepalive.writeSecureSettingsDenied;
  if(selfHeal&&denied){
   checks.push(item('guard','Accessibility self-heal','warn',
    'Permission granted, but this device firmware still refuses writes to secure settings, so accessibility cannot be restored automatically. For a persistent fix, use an external watchdog or re-enable it manually'));
  }else{
   checks.push(item('guard','Accessibility self-heal',selfHeal?'ok':'unknown',
    selfHeal
     ?'Granted: if the system revokes accessibility it is restored within seconds'
     :'Not granted: accessibility cannot be restored automatically after the system revokes it. On the TV, enable "Network debugging" and run adb shell pm grant com.studyontv.tv android.permission.WRITE_SECURE_SETTINGS'));
  }
 }

 if(monitor.notificationListener){
  checks.push(item('listener','Notification listener revival','ok',
   monitor.notificationListenerConnected?'Connected; if the system force-stops the app, it brings the control service back':'Granted; waiting for the system to connect'));
 }else{
  checks.push(item('listener','Notification listener revival','unknown',
   'Off (optional). After a force-stop the notification service can restart the app; notification content is never read. If the TV has no entry for it, enable it via ADB'));
 }

 if(keepalive.ignoringBattery){
  checks.push(item('battery','Battery optimization','ok','Battery optimization ignored; the app is less likely to be killed in the background'));
 }else if(tv){
  checks.push(item('battery','Battery optimization','unknown','TVs usually have no battery optimization option; if your system does, set it to unrestricted'));
 }else if(monitor.service&&monitor.accessibility&&autostart.ok){
  // #233：MIUI 等系统把省电策略独立管理或在电池优化列表中隐藏第三方应用，isIgnoringBatteryOptimizations 仍返回 false；
  // 核心守护（服务、无障碍、开机自启）均正常时降级为「待确认」，避免持续红黄告警困扰家长。
  checks.push(item('battery','Battery optimization','unknown','The system has not marked battery optimization as ignored, but the control service, accessibility and autostart are all working. On some Xiaomi/MIUI devices set "App info → Battery saver" to unrestricted; if the option is absent, ignore this'));
 }else{
  checks.push(item('battery','Battery optimization','warn','Still subject to battery optimization; may be killed after long idle periods'));
 }

 if(!tv&&Number(keepalive.sdk)>=33){
  checks.push(item('notifications','Notifications',keepalive.notifications?'ok':'warn',
   keepalive.notifications?'Can show the persistent "Screen time management active" notification':'Notifications are off, so a foreground service failure is easy to miss'));
 }

 if(!autostart.known){
  checks.push(item('autostart','Autostart on boot','unknown','This device does not report a boot count, so autostart cannot be detected automatically; enabling the accessibility service is recommended'));
 }else if(autostart.pending){
  checks.push(item('autostart','Autostart on boot','unknown','Just installed or updated; restart the device once to confirm it works'));
 }else if(autostart.ok){
  checks.push(item('autostart','Autostart on boot','ok',startedText(autostart)+(autostart.bootBroadcast?', boot broadcast received':'')));
 }else{
  checks.push(item('autostart','Autostart on boot','warn',`${startedText(autostart)}. The system may have blocked autostart; follow the brand-specific steps below to allow it.`));
 }

 return checks;
}

export function keepAliveSummary(device:any):KeepAliveSummary{
 if(!device)return{level:'unknown',text:'Reading device status',problems:0,pending:0};
 const checks=keepAliveChecks(device);
 const problems=checks.filter(c=>c.level==='warn').length;
 const pending=checks.filter(c=>c.level==='unknown').length;
 if(problems>0)return{level:'warn',text:`${problems} item${problems > 1 ? 's' : ''} to fix`,problems,pending};
 if(pending>0)return{level:'unknown',text:`Mostly fine, ${pending} to confirm`,problems,pending};
 return{level:'ok',text:'All good',problems:0,pending:0};
}

export function brandTip(device:any):string{
 if(device?.keepalive?.brandTip)return device.keepalive.brandTip;
 return device?.flavor==='tv'
  ?'On the TV go to Settings → Apps, find StudyOnTV, allow autostart, then allow background running. Entry names differ slightly by brand.'
  :'On the phone go to Settings → Apps, find StudyOnTV, allow autostart and background activity, and set the battery policy to unrestricted.';
}

export function debugStatus(device:any):DebugStatus{
 const keepalive=device?.keepalive||{};
 return{usb:!!keepalive.usbDebugging,developer:!!keepalive.developerOptions};
}

export function debugText(device:any):string{
 const status=debugStatus(device);
 return `- Developer options: ${status.developer?'on':'off'}\n- USB debugging: ${status.usb?'on':'off'}`;
}