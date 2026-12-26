/*
 * This file is part of "SnipSnap Wiki/Weblog".
 *
 * Copyright (c) 2003 Fraunhofer Gesellschaft
 * Fraunhofer Institute Computer Architecture and Software Technology
 * All Rights Reserved.
 *
 * Please visit http://snipsnap.org/ for updates and contact.
 *
 * --LICENSE NOTICE--
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU General Public License
 * as published by the Free Software Foundation; either version 2
 * of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 675 Mass Ave, Cambridge, MA 02139, USA.
 * --LICENSE NOTICE--
 */
 
package org.snipsnap.graph.renderer;

import java.io.*;
import java.util.*;

import org.snipsnap.graph.context.GraphRendererContext;
import org.snipsnap.graph.context.RendererContext;
import org.snipsnap.graph.context.UrlContext;
import org.snipsnap.graph.dimensions.Dim;
import org.snipsnap.graph.graph.Graph;
import org.snipsnap.graph.graph.Node;


public class HtmlMapRenderer extends Calculation implements Renderer{
		
  private Graph graph;
  private Map<String, String[]> urlMap;
  private ImageGraphRenderer renderer;
 
  public void render(Graph graph, OutputStream out, RendererContext context){
    this.graph = graph;
    this.renderer = (ImageGraphRenderer)((UrlContext)context).getRenderer();
    Dim picDim = calculate(graph, renderer, context);  //in Superclass
    ((GraphRendererContext)context).setPicDim(picDim);

    urlMap = getUrlMap();
    String mapName=((UrlContext)(context)).getMapName();    
    writeUrlFile(urlMap,out,mapName);  
  }
  
	private Map<String, String[]> getUrlMap(){
			urlMap = new HashMap<>();
			iterate(graph.getRoot(),1);
			return urlMap;
	}
    
  private void writeUrlFile(Map<String, String[]> urlMap,OutputStream out, String mapName) {
    try{     
      BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(out));
      bw.write("<map name=\""+mapName+"\">"); 
      bw.newLine(); 
      Set<String> keys = urlMap.keySet();
      Iterator<String> iterator = keys.iterator();
      while(iterator.hasNext()){
        String key = iterator.next();
        String href = (urlMap.get(key))[0];
        String alt = (urlMap.get(key))[1];
        bw.write("<area shape=\"rect\" coords=\""+key+"\" href=\"" + href+"\" alt=\""+alt+"\">");
        bw.newLine();
      }
      bw.write("</map>"); 
      bw.newLine();
      bw.close();
    } 
    catch(IOException ie){}
  }
		
	private void iterate(Node node,int row){
		ArrayList<Node> nodeList = node.getChildrenList();
		Iterator<Node> iterator = nodeList.iterator();
		String url = node.getAttribute("url");  
		if(url!=null) {
			int x1 = node.getX();
			int x2 = node.getX()+node.getWidth();
			int y1 = node.getY();
			int y2 = node.getY()+node.getHeight();
			/*if(renderer.getKind()==1){
				 y1=y1-node.getHeight()/2;
				 y2=y2-node.getHeight()/2;
			}*/
			String coord = ""+x1+","+y1+","+x2+","+y2;
			String [] str = new String[2];
			str[0]=url;
			str[1]=node.getName();
			urlMap.put(coord,str);
		}
		while(iterator.hasNext()){
			node = iterator.next();        
			iterate(node,row+1);
		}
	}
}
