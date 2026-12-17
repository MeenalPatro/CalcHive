package com.equalora.app;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class ToolCatalog {
    public static final class Tool {
        public final String id, name, category, keywords;
        public Tool(String id, String name, String category, String keywords) { this.id=id; this.name=name; this.category=category; this.keywords=keywords; }
    }
    private static final List<Tool> TOOLS = Arrays.asList(
        t("simple","Simple Calculator","Basic & Scientific","arithmetic expression math"), t("scientific","Scientific Calculator","Basic & Scientific","sin cos tan log power factorial"),
        t("percentage","Percentage Calculator","Basic & Scientific","percent increase decrease"),
        t("bmi","BMI Calculator","Health & Fitness","weight height health"), t("water","Water Intake Calculator","Health & Fitness","water hydration weight age"),
        t("calorie_burn_gain","Calorie Burn & Gain Calculator","Health & Fitness","calorie burn calorie calories burned workout calories exercise calories exercise workout gain weight intake maintenance bmr tdee fitness"), t("body_fat","Body Fat Estimator","Health & Fitness","body fat percentage estimate navy circumference waist neck hip lean mass fitness"), t("menstrual_cycle","Menstrual Cycle Predictor","Health & Fitness","period menstrual cycle calendar cycle length ovulation symptoms cramps reminders wellness"),
        t("sgpa","SGPA to CGPA","Education & Mathematics","semester credits grade"), t("cgpa_percent","CGPA to Percentage","Education & Mathematics","grade university formula"), t("percent_cgpa","Percentage to CGPA","Education & Mathematics","grade university formula"), t("grade","Grade Calculator","Education & Mathematics","marks subjects assessments percentage letter grade"),
        t("hcf_lcm","HCF & LCM","Education & Mathematics","highest common factor least multiple"), t("prime","Prime Number Checker","Education & Mathematics","number prime"), t("number_base","Number System Converter","Utilities & Technology","binary decimal octal hexadecimal base"), t("radix_converter","Binary, Octal, Decimal and Hexadecimal Converter","Utilities & Technology","binary octal decimal hexadecimal base 2 8 10 16"), t("ascii","ASCII Converter","Utilities & Technology","text ascii decimal character code"), t("base64","Base64 Encoder/Decoder","Utilities & Technology","base64 encode decode utf8"),
        t("npr_ncr","Permutation & Combination","Education & Mathematics","npr ncr probability"), t("probability","Probability Calculator","Education & Mathematics","events outcomes"), t("statistics","Statistics Calculator","Education & Mathematics","mean median mode range variance standard deviation sum count population"), t("matrix","Matrix Calculator","Education & Mathematics","matrix addition subtraction multiplication determinant"),
        t("length","Length & Distance Converter","Unit & Everyday Converters","distance km mile inch foot metre"), t("weight","Weight & Mass Converter","Unit & Everyday Converters","mass kg gram pound ounce"), t("temperature","Temperature Converter","Unit & Everyday Converters","celsius fahrenheit kelvin"), t("speed","Speed Converter","Unit & Everyday Converters","speed kmh mph metres second"), t("fuel","Fuel Efficiency Converter","Unit & Everyday Converters","km per litre l per 100 km mpg"), t("currency","Currency Converter","Unit & Everyday Converters","currency manual exchange rate"), t("cooking","Cooking Unit Converter","Unit & Everyday Converters","cup ml tablespoon teaspoon density ingredient"), t("area","Area Converter","Unit & Everyday Converters","area square metre acre hectare"), t("volume","Volume Converter","Unit & Everyday Converters","litre gallon millilitre"), t("prefix","Metric Prefix Converter","Unit & Everyday Converters","metric prefix kilo milli micro"), t("energy","Food Calorie & Energy Converter","Unit & Everyday Converters","kcal calorie joule"), t("land","Land Area Converter","Unit & Everyday Converters","acre hectare bigha guntha india"), t("large_number","Large Number Converter","Unit & Everyday Converters","thousand lakh crore million billion"), t("gold","Gold Weight Converter","Unit & Everyday Converters","gold tola troy ounce grams"), t("time","Time Converter","Unit & Everyday Converters","seconds minutes hours days"), t("storage","Data Storage Converter","Utilities & Technology","bit byte kb mb gb tb"),
        t("age","Age Calculator","Date & Time","date of birth years months days"), t("age_difference","Age Difference Calculator","Date & Time","compare birthdays older years months days"), t("working_days","Working Days Calculator","Date & Time","weekdays weekends business days saturday sunday holidays"), t("days","Days Calculator","Date & Time","date difference inclusive"), t("world_clock","World Clock","Date & Time","world clock global city cities country time zone timezone time difference"), t("simple_interest","Simple Interest","Finance & Money","principal rate duration"), t("compound_interest","Compound Interest","Finance & Money","principal rate compounding"), t("emi","EMI Calculator","Finance & Money","loan monthly payment interest"), t("loan","Loan Eligibility Estimator","Finance & Money","income obligation loan tenure"), t("gst","GST Calculator","Finance & Money","tax goods services add remove"), t("discount","Discount Calculator","Finance & Money","price savings discount"), t("profit_loss","Profit & Loss","Finance & Money","cost selling profit loss"), t("salary","Salary Breakdown","Finance & Money","gross allowances deductions net"), t("savings","Savings Goal Calculator","Finance & Money","goal monthly savings"), t("sip","SIP Return Estimator","Finance & Money","monthly investment return"), t("fd_rd","FD/RD Maturity","Finance & Money","fixed recurring deposit maturity"), t("tip_split","Tip & Bill Split","Shared Expenses","tip bill people"), t("electric_bill","Electricity Bill Estimator","Utilities & Technology","electricity kwh tariff"), t("electric_use","Electricity Consumption","Utilities & Technology","appliance watts usage kwh"), t("mileage","Fuel Mileage Calculator","Utilities & Technology","fuel mileage km per litre distance cost"), t("shared_expenses","Split Expenses","Shared Expenses","roommate friends expenses settlement"),
        t("formula","Formula Calculator","Education & Mathematics","rectangle triangle pythagorean speed density")
    );
    private static Tool t(String id,String name,String category,String keys){ return new Tool(id,name,category,keys); }
    public static List<Tool> all(){ return all(false); }
    public static List<Tool> all(boolean descending){ return sorted(TOOLS,descending); }
    public static Tool find(String id){ for(Tool t:TOOLS) if(t.id.equals(id)) return t; return TOOLS.get(0); }
    public static boolean isAvailable(String id){ for(Tool t:TOOLS) if(t.id.equals(id)) return true; return false; }
    public static List<Tool> category(String category){ List<Tool> out=new ArrayList<>(); for(Tool t:TOOLS) if(t.category.equals(category)) out.add(t); return sorted(out); }
    public static List<Tool> search(String q){ return search(q,false); }
    public static List<Tool> search(String q,boolean descending){ if(q==null||q.trim().isEmpty()) return Collections.emptyList(); List<Tool> out=new ArrayList<>(); for(Tool t:all(descending)) if(matches(t,q)) out.add(t); return out; }
    public static List<Tool> searchFavourites(Set<String> favouriteIds,String query,String filter){
        if(favouriteIds==null||favouriteIds.isEmpty())return Collections.emptyList();
        List<Tool> out=new ArrayList<>();
        String q=SearchMatcher.normalize(query);
        for(Tool tool:all()){
            if(!favouriteIds.contains(tool.id)||!matchesFilter(tool.id,tool.category,filter))continue;
            if(q.isEmpty()||matches(tool,q))out.add(tool);
        }
        return out;
    }
    public static boolean matches(Tool t,String query){
        return t!=null&&SearchMatcher.contains(query,t.name,t.category,t.keywords);
    }
    public static boolean matchesCategoryTool(Tool t,String query){
        return t!=null&&SearchMatcher.contains(query,t.name);
    }
    public static boolean matchesCategory(String category,String query){
        // More displays category cards, so only fields belonging to that card
        // may qualify it. A member tool's name/keywords must not make the
        // category itself appear for an unrelated query.
        return category!=null&&SearchMatcher.contains(query,category);
    }
    public static boolean matchesFilter(String id,String category,String filter){
        if(filter==null||filter.equalsIgnoreCase("All"))return true;
        String cat=category==null?"":category.toLowerCase(Locale.ROOT);
        if(filter.equalsIgnoreCase("Finance"))return cat.contains("finance");
        if(filter.equalsIgnoreCase("Health"))return cat.contains("health");
        if(filter.equalsIgnoreCase("Converters"))return isConverter(id);
        if(filter.equalsIgnoreCase("Calculators"))return !isConverter(id)&&!cat.contains("finance")&&!cat.contains("health")&&!cat.contains("shared expenses");
        return cat.contains(filter.toLowerCase(Locale.ROOT));
    }
    public static boolean isConverter(String id){
        switch(id){case "length":case "weight":case "temperature":case "speed":case "fuel":case "currency":case "cooking":case "area":case "volume":case "prefix":case "energy":case "land":case "large_number":case "gold":case "time":case "storage":case "number_base":case "radix_converter":case "ascii":case "base64":return true;default:return false;}
    }
    private static List<Tool> sorted(List<Tool> source){
        return sorted(source,false);
    }
    private static List<Tool> sorted(List<Tool> source,boolean descending){
        List<Tool> out=new ArrayList<>(source);
        Comparator<Tool> byName=(a,b)->a.name.compareToIgnoreCase(b.name);
        if(descending)byName=byName.reversed();
        Comparator<Tool> toolOrder=Comparator.comparingInt((Tool t)->categoryIndex(t.category)).thenComparing(byName).thenComparing(t->t.id);
        Collections.sort(out,toolOrder);
        return out;
    }
    private static int categoryIndex(String category){int i=categories().indexOf(category);return i<0?categories().size():i;}
    public static List<String> categories(){ return Arrays.asList("Basic & Scientific","Education & Mathematics","Health & Fitness","Finance & Money","Unit & Everyday Converters","Date & Time","Utilities & Technology","Shared Expenses"); }
}
