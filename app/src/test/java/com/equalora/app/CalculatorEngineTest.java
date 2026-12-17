package com.equalora.app;

import org.junit.Test;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import static org.junit.Assert.*;

public class CalculatorEngineTest {
    private CalculatorEngine.Result run(String id,String... values){return CalculatorEngine.calculate(id,values,10,10,0,1,true);}
    @Test public void arithmeticUsesPrecedenceAndParentheses(){assertEquals("14",run("simple","2 + 3 * 4").value);assertEquals("20",run("simple","(2 + 3) * 4").value);}
    @Test public void requiredExamplesAndExponentPrecedenceAreCorrect(){
        assertEquals("1045",run("simple","125 × 8 + 45").value.replace(",",""));
        assertEquals("-4",run("scientific","-2^2").value);
        assertEquals("0.25",run("scientific","2^-2").value);
        assertEquals("6 / 36",run("hcf_lcm","12","18").value);
        assertEquals("212 Fahrenheit",run("temperature","100").value);
        assertTrue(run("bmi","65","165").value.startsWith("23.88"));
        assertEquals("366 days (exclusive)",run("days","2024-01-01","2025-01-01","exclusive").value);
    }
    @Test public void scientificSupportsDegreeTrigPercentAndFactorial(){assertTrue(run("scientific","sin(30)").value.startsWith("0.5"));assertEquals("170",run("simple","20% * 850").value);assertEquals("120",run("scientific","5!").value);}
    @Test public void scientificAngleModesPowersAndDomainErrorsWork(){
        assertTrue(CalculatorEngine.expression("sin(100)",true,"GRAD").value.startsWith("1"));
        assertTrue(CalculatorEngine.expression("cos(200)",true,"GRAD").value.startsWith("-1"));
        assertTrue(CalculatorEngine.expression("asin(1)",true,"GRAD").value.startsWith("100"));
        assertTrue(CalculatorEngine.expression("sin(pi/2)",true,"RAD").value.startsWith("1"));
        assertEquals("8",CalculatorEngine.expression("2^3",true,"DEG").value);
        assertEquals("1000",CalculatorEngine.expression("10^3",true,"DEG").value.replace(",",""));
        assertEquals("6",CalculatorEngine.expression("sqrt(9)+3",true,"DEG").value);
        assertFriendlyExpressionError("sqrt(-1)","Square root");
        assertFriendlyExpressionError("log(0)","Logarithm");
        assertFriendlyExpressionError("1/0","divide by zero");
        assertFriendlyExpressionError("tan(90)","Tangent");
        assertFriendlyExpressionError("171!","Factorial");
    }

    private void assertFriendlyExpressionError(String expression,String messagePart){
        try{CalculatorEngine.expression(expression,true,"DEG");fail("Expected expression to be rejected: "+expression);}
        catch(IllegalArgumentException ex){assertTrue(ex.getMessage(),ex.getMessage().contains(messagePart));}
    }
    @Test public void removedTrigAndCircleToolsAreAbsentButOtherMathToolsRemain(){
        assertFalse(ToolCatalog.isAvailable("trig"));
        assertFalse(ToolCatalog.category("Basic & Scientific").stream().anyMatch(t->t.id.equals("trig")||t.id.equals("formula")));
        assertFalse(ToolCatalog.category("Education & Mathematics").stream().anyMatch(t->t.id.equals("trig")));
        assertTrue(ToolCatalog.category("Education & Mathematics").stream().anyMatch(t->t.id.equals("formula")));
        assertTrue(ToolCatalog.search("trigonometry").isEmpty());
        assertTrue(ToolCatalog.search("trig").isEmpty());
        assertTrue(ToolCatalog.search("circle").isEmpty());
        assertTrue(ToolCatalog.search("rectangle").stream().anyMatch(t->t.id.equals("formula")));
        assertTrue(ToolCatalog.search("hcf").stream().anyMatch(t->t.id.equals("hcf_lcm")));
        assertEquals("A = length × width",run("formula","4","5","Rectangle area").summary);
        assertEquals("A = ½ × base × height",run("formula","4","5","Triangle area").summary);
        assertTrue(run("scientific","cos(0)").value.startsWith("1"));
    }
    @Test public void bmiAndEmiProduceUsefulResults(){assertTrue(run("bmi","65","165").value.contains("Normal weight"));assertTrue(run("bmi","65","5","5","ft").value.contains("Normal weight"));assertTrue(run("emi","500000","8.5","60").value.contains("Total interest"));assertTrue(run("emi","1200","0","12").value.contains("100"));}
    @Test public void temperatureAndFuelConversionUseCorrectScales(){assertEquals("212 Fahrenheit",run("temperature","100").value);assertEquals("10 L/100 km",run("fuel","10").value);}
    @Test public void kitchenMassToVolumeRequiresDensity(){CalculatorEngine.Result r=CalculatorEngine.calculate("cooking",new String[]{"80","0.8"},10,10,5,0,true);assertEquals("100 ml",r.value);}
    @Test public void matrixMultiplicationAndDeterminantsWork(){assertEquals("19  22\n43  50\n",run("matrix","1,2;3,4","5,6;7,8","×").value);assertEquals("-2",run("matrix","1,2;3,4","","det").value);}
    @Test public void percentageModesAndGstCanBeRemoved(){assertEquals("Increased value",run("percentage","10","200","increase").summary);assertEquals("Base / GST included",run("gst","118","18","remove").summary);assertEquals("100 / 18 / 118",run("gst","100","18").value);}
    @Test public void tipBillSplitTreatsAnEmptyTipAsZeroAndShowsTheTipAmount(){
        assertEquals("Total / each",run("tip_split","100","","3").summary);
        assertEquals("100 / 33.33\nTip amount: 0",run("tip_split","100","","3").value);
        assertEquals("115 / 38.33\nTip amount: 15",run("tip_split","100","15","3").value);
    }
    @Test public void statisticsCalculatorReturnsAllPopulationStatistics(){
        CalculatorEngine.Result result=run("statistics","10, 20, 30 40");
        assertEquals("Statistical results",result.summary);
        assertTrue(result.value.contains("Mean: 25"));
        assertTrue(result.value.contains("Median: 25"));
        assertTrue(result.value.contains("Mode: No mode"));
        assertTrue(result.value.contains("Range: 30"));
        assertTrue(result.value.contains("Population variance: 125"));
        assertTrue(result.value.contains("Population standard deviation: 11.18"));
        assertTrue(result.value.contains("Sum: 100"));
        assertTrue(result.value.contains("Count: 4"));
    }
    @Test public void statisticsCalculatorSupportsMultipleModesNegativeDecimalsAndSingleValues(){
        CalculatorEngine.Result multiple=run("statistics","-2.5, 1.5 1.5 -2.5");
        assertTrue(multiple.value.contains("Mode: -2.5, 1.5"));
        assertTrue(multiple.value.contains("Range: 4"));
        assertTrue(multiple.value.contains("Population variance: 4"));
        assertTrue(multiple.value.contains("Sum: -2"));
        CalculatorEngine.Result single=run("statistics","-7.25");
        assertTrue(single.value.contains("Mean: -7.25"));
        assertTrue(single.value.contains("Median: -7.25"));
        assertTrue(single.value.contains("Mode: No mode"));
        assertTrue(single.value.contains("Range: 0"));
        assertTrue(single.value.contains("Population variance: 0"));
        assertTrue(single.value.contains("Population standard deviation: 0"));
        assertTrue(single.value.contains("Count: 1"));
    }
    @Test(expected=IllegalArgumentException.class) public void statisticsCalculatorRejectsEmptyInput(){run("statistics","   ");}
    @Test(expected=IllegalArgumentException.class) public void statisticsCalculatorRejectsInvalidInput(){run("statistics","10, nope, 20");}
    @Test(expected=IllegalArgumentException.class) public void statisticsCalculatorRejectsEmptyCommaDelimitedValues(){run("statistics","10,,20");}
    @Test public void baseConverterHandlesNegativeAndLargeNumbers(){
        CalculatorEngine.Result decimal=CalculatorEngine.calculate("number_base",new String[]{"10"},10,10,0,1,true);
        assertTrue(decimal.value.contains("Binary: 1010"));
        assertTrue(decimal.value.contains("Octal: 12"));
        assertTrue(decimal.value.contains("Hex: A"));
        CalculatorEngine.Result negative=CalculatorEngine.calculate("number_base",new String[]{"-10"},10,10,0,1,true);
        assertTrue(negative.value.contains("Binary: -1010"));
        CalculatorEngine.Result large=CalculatorEngine.calculate("number_base",new String[]{"123456789012345678901234567890"},10,10,0,1,true);
        assertTrue(large.value.contains("123456789012345678901234567890"));
    }
    @Test public void financeAndCatalogValidateInputsAndExposeFuelMileage(){
        assertEquals("2000 / 12000",run("simple_interest","10000","10","2").value.replace(",",""));
        assertEquals("1000 / 180 / 1180",run("gst","1000","18").value.replace(",",""));
        assertEquals("Fuel Mileage Calculator",ToolCatalog.find("mileage").name);
        assertTrue(run("mileage","100","5","10").value.startsWith("20 km/L"));
    }
    @Test public void discountCalculatorSupportsPercentAndFixedAmount(){
        assertEquals("Discount Calculator",ToolCatalog.find("discount").name);
        assertEquals("Savings / final price",run("discount","200","15").summary);
        assertEquals("30 / 170",run("discount","200","15").value);
        assertEquals("40 / 160",run("discount","200","40","amount").value);
        assertEquals("Simple Calculator",ToolCatalog.find("simple").name);
    }
    @Test public void catalogIsGroupedDeterministicallyAndSearchUsesSharedRegistry(){
        List<ToolCatalog.Tool> tools=ToolCatalog.all();
        Set<String> ids=new HashSet<>();
        int priorCategory=-1;
        String priorName="";
        for(ToolCatalog.Tool tool:tools){
            assertTrue("duplicate tool id: "+tool.id,ids.add(tool.id));
            int category=ToolCatalog.categories().indexOf(tool.category);
            assertTrue("unknown category: "+tool.category,category>=0);
            assertTrue("category order regressed",category>=priorCategory);
            if(category==priorCategory)assertTrue("tool names are not alphabetical",tool.name.compareToIgnoreCase(priorName)>=0);
            if(category!=priorCategory)priorName="";
            priorCategory=category;priorName=tool.name;
        }
        assertEquals("BMI Calculator",ToolCatalog.search("BMI").get(0).name);
        assertTrue(ToolCatalog.search("temperature").stream().anyMatch(t->t.id.equals("temperature")));
        assertTrue(ToolCatalog.search("loan").stream().anyMatch(t->t.id.equals("emi")));
        assertTrue(ToolCatalog.search("CGPA").stream().anyMatch(t->t.id.equals("cgpa_percent")));
        assertTrue(ToolCatalog.search("binary").stream().anyMatch(t->t.id.equals("number_base")));
        assertEquals(tools.size(),ids.size());
    }
    @Test public void catalogSearchTrimsAndMatchesCasePartialNamesAndAliases(){
        assertTrue(ToolCatalog.search("  bMi  ").stream().anyMatch(t->t.id.equals("bmi")));
        assertTrue(ToolCatalog.search("BMI calculator").stream().anyMatch(t->t.id.equals("bmi")));
        assertTrue(ToolCatalog.search("percentage").stream().anyMatch(t->t.id.equals("percentage")));
        assertTrue(ToolCatalog.search("Temperature").stream().anyMatch(t->t.id.equals("temperature")));
        assertTrue(ToolCatalog.search("CGPA").stream().anyMatch(t->t.id.equals("sgpa")||t.id.equals("cgpa_percent")));
        assertTrue(ToolCatalog.search("loan").stream().anyMatch(t->t.id.equals("emi")));
        assertTrue(ToolCatalog.search("binary").stream().anyMatch(t->t.id.equals("number_base")));
        assertTrue(ToolCatalog.search(" EMI ").stream().anyMatch(t->t.id.equals("emi")));
        assertTrue(ToolCatalog.search("gst").stream().anyMatch(t->t.id.equals("gst")));
        assertTrue(ToolCatalog.search("nothing matches this").isEmpty());
        assertTrue(ToolCatalog.search("  ").isEmpty());
        assertEquals(ToolCatalog.search("loan").size(),ToolCatalog.search("loan").stream().map(t->t.id).distinct().count());
    }
    @Test public void favouritesSearchOnlyReturnsSavedMatchingToolsAndHonoursFilters(){
        Set<String> saved=new HashSet<>(Arrays.asList("emi","bmi","temperature"));
        List<ToolCatalog.Tool> loan=ToolCatalog.searchFavourites(saved," loan ","All");
        assertEquals(1,loan.size());assertEquals("emi",loan.get(0).id);
        List<ToolCatalog.Tool> finance=ToolCatalog.searchFavourites(saved,"","Finance");
        assertEquals(1,finance.size());assertEquals("emi",finance.get(0).id);
        assertTrue(ToolCatalog.searchFavourites(saved,"gst","All").isEmpty());
        assertTrue(ToolCatalog.searchFavourites(new HashSet<>(),"bmi","All").isEmpty());
    }
    @Test public void historyTextSearchUsesStrictSubstringWithinActualFields(){
        assertTrue(LocalStore.matchesHistoryText("EMI Calculator","Finance & Money","₹500000 loan","₹10259 / month","  LOAN  "));
        assertTrue(LocalStore.matchesHistoryText("Temperature Converter","Unit & Everyday Converters","100 C","212 Fahrenheit","temperature"));
        assertFalse(LocalStore.matchesHistoryText("EMI Calculator","Finance & Money","loan","10259","loan 10259"));
        assertFalse(LocalStore.matchesHistoryText("Simple Calculator","Basic & Scientific","4 + 7","11","K"));
        assertFalse(LocalStore.matchesHistoryText("Simple Calculator","Basic & Scientific","4 + 7","11","GST"));
        assertTrue(LocalStore.matchesHistoryText("Simple Calculator","Basic & Scientific","4 + 7","11"," "));
    }
    @Test public void catalogSearchUsesStrictSingleLetterAndConsecutiveSubstrings(){
        assertTrue(ToolCatalog.search("K").stream().allMatch(t->(t.name+" "+t.category+" "+t.keywords).toLowerCase().contains("k")));
        assertFalse(ToolCatalog.search("K").stream().anyMatch(t->t.id.equals("bmi")));
        assertTrue(ToolCatalog.search("C").stream().allMatch(t->(t.name+" "+t.category+" "+t.keywords).toLowerCase().contains("c")));
        assertTrue(ToolCatalog.search("BI").stream().allMatch(t->(t.name+" "+t.category+" "+t.keywords).toLowerCase().contains("bi")));
        assertTrue(ToolCatalog.search("BMI").stream().anyMatch(t->t.id.equals("bmi")));
        assertTrue(ToolCatalog.search("qzx-no-match").isEmpty());
    }
    @Test(expected=IllegalArgumentException.class) public void invalidSgpaIsRejected(){run("sgpa","8,11","");}
    @Test(expected=IllegalArgumentException.class) public void negativeGstAmountIsRejected(){run("gst","-100","18");}
    @Test(expected=IllegalArgumentException.class) public void invalidDateTextIsRejected(){run("days","2024-01-01suffix","2024-01-02","exclusive");}
    @Test public void weightedSgpaAndUnevenExpenseBalancesSettle(){assertTrue(run("sgpa","8,9","2,4").value.startsWith("8.67"));String result=ExpenseSettlement.summarize(Arrays.asList("A","B","C"),new double[]{100,0,0});assertTrue(result.contains("B pays A"));assertTrue(result.contains("C pays A"));}
    @Test(expected=IllegalArgumentException.class) public void divisionByZeroIsRejected(){run("simple","5 / 0");}
}
