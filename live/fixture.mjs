export function source(mode){
 return 'package parcel;\nimport org.junit.jupiter.api.*;\npublic class FeeTest {\n'+
 ' int fee(int grams){ if(grams<0) throw new IllegalArgumentException(); return grams'+(mode==='fail'?'<':'<=')+'1000 ? '+(mode==='multiple'?800:500)+' : 800; }\n'+
 ' @Test void above(){ Assertions.assertEquals(800,fee(1001)); }\n'+
 ' @Test void below(){ Assertions.assertEquals(500,fee(999)); }\n'+
 (mode==='skip'?' @Disabled':'')+' @Test void boundary(){ Assertions.assertEquals(500,fee(1000)); }\n'+
 ' @Test void negative(){ Assertions.assertThrows(IllegalArgumentException.class,()->fee(-1)); }\n}\n'
}
