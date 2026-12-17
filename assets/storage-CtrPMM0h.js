function a(t){return t==="local"?localStorage:sessionStorage}function n(t,r){try{return a(t).getItem(r)}catch{return null}}function o(t,r){try{const e=JSON.parse(n(t,r)??"[]");return Array.isArray(e)?e:[]}catch{return[]}}function s(t,r,e){try{a(t).setItem(r,e)}catch{}}export{n as a,o as l,s};
//# sourceMappingURL=storage-CtrPMM0h.js.map
