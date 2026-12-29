package dev.astralindustries.manual;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.ArrayList;
import java.util.Arrays;

public final class FieldManualRecipes {
    public record Recipe(String id,String kind,int width,int height,String output,int count,List<String> inputs) {}
    public static final List<Recipe> ALL=load();
    private static List<Recipe> load() {
        var result=new ArrayList<Recipe>();
        try(var stream=FieldManualRecipes.class.getResourceAsStream("/assets/astral_industries/manual/recipes.tsv")) {
            if(stream==null)throw new IllegalStateException("Missing manual recipe references");
            try(var reader=new BufferedReader(new InputStreamReader(stream,StandardCharsets.UTF_8))){
                for(String line;(line=reader.readLine())!=null;){
                    String[] fields=line.split("\\t",-1);
                    if(fields.length!=7)throw new IllegalStateException("Invalid recipe reference");
                    result.add(new Recipe(fields[0],fields[1],Integer.parseInt(fields[2]),Integer.parseInt(fields[3]),fields[4],Integer.parseInt(fields[5]),List.copyOf(Arrays.asList(fields[6].split(",",-1)))));
                }
            }
        } catch(java.io.IOException e){throw new IllegalStateException("Cannot read manual recipe references",e);}
        return List.copyOf(result);
    }
    public static List<Recipe> forItem(String id) {
        return ALL.stream().filter(r->r.output().equals(id)).toList();
    }
    public static List<Recipe> forPage(FieldManualPages.Page page) {
        return ALL.stream().filter(r->page.items().contains(r.output())).toList();
    }
    private FieldManualRecipes(){}
}
