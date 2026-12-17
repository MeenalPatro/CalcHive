package com.equalora.app;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public final class CalculatorEngine {
    private static int decimalPlaces=2; public static void setDecimalPlaces(int d){decimalPlaces=Math.max(0,Math.min(8,d));}
    public static class Result { public final String summary, value; public Result(String s,String v){summary=s;value=v;} }
    public static String[] fields(String id){
        switch(id){
            case "simple": case "scientific": return new String[]{"Expression (example: 12 × (4 + 2))"};
            case "bmi": return new String[]{"Weight (kg)","Height (cm or feet)","Additional inches (feet mode only)"}; case "water": return new String[]{"Age (years)","Weight (kg)","Activity adjustment (ml, optional)"};
            case "percentage": return new String[]{"Value A","Value B / base"}; case "hcf_lcm": return new String[]{"First integer","Second integer"}; case "prime": return new String[]{"Integer to check"}; case "number_base": return new String[]{"Number"};
            case "npr_ncr": return new String[]{"n (items)","r (selection)"}; case "probability": return new String[]{"P(A), from 0 to 1","P(B), from 0 to 1"}; case "statistics": return new String[]{"Numbers (commas or spaces)"}; case "matrix": return new String[]{"Matrix A rows separated by ; and columns by ,","Matrix B (optional for determinant)"};
            case "sgpa": return new String[]{"Semester SGPAs separated by commas","Semester credits (optional comma-separated list)"}; case "cgpa_percent": return new String[]{"CGPA","Percentage multiplier (default 9.5)"}; case "percent_cgpa": return new String[]{"Percentage","Percentage multiplier (default 9.5)"};
            case "age": return new String[]{"Date of birth (yyyy-MM-dd)"}; case "days": return new String[]{"Start date (yyyy-MM-dd)","End date (yyyy-MM-dd)"};
            case "simple_interest": return new String[]{"Principal","Annual rate (%)","Duration (years)"}; case "compound_interest": return new String[]{"Principal","Annual rate (%)","Duration (years)","Compounds per year"}; case "emi": return new String[]{"Loan amount","Annual rate (%)","Duration"}; case "loan": return new String[]{"Monthly income","Existing monthly payments","Annual rate (%)","Duration","Maximum EMI share of income (%) (default 40)"};
            case "gst": return new String[]{"Amount","GST rate (%)"}; case "discount": return new String[]{"Original price","Discount (%)"}; case "profit_loss": return new String[]{"Cost price","Selling price"}; case "salary": return new String[]{"Base salary","Allowances","Deductions"}; case "savings": return new String[]{"Target amount","Current savings","Monthly saving"}; case "sip": return new String[]{"Monthly investment","Expected annual return (%)","Duration (years)"}; case "fd_rd": return new String[]{"Deposit amount","Annual rate (%)","Duration (years)","Compounds per year"}; case "tip_split": return new String[]{"Bill amount","Tip (%)","People"}; case "electric_bill": return new String[]{"Energy used (kWh)","Tariff per kWh"}; case "electric_use": return new String[]{"Appliance power (W)","Number of appliances","Hours per day","Days","Tariff per kWh"}; case "mileage": return new String[]{"Distance travelled (km)","Fuel used (litres)","Fuel price per litre"};
            case "formula": return new String[]{"Value 1 (length / base / distance)","Value 2 (width / height / time)"};
            case "shared_expenses": return new String[]{"Participants separated by commas","Expense amount","Payer name","Description (optional)"};
            case "currency": return new String[]{"Amount","Manual rate: target units per 1 source unit"}; case "cooking": return new String[]{"Amount","Ingredient density (g/ml, for mass-volume only)"};
            default: return new String[]{"Value"};
        }
    }
    public static String[] units(String id){
        switch(id){case "length":return new String[]{"metre","kilometre","centimetre","millimetre","mile","yard","foot","inch"};case "weight":return new String[]{"kilogram","gram","milligram","pound","ounce","tonne"};case "temperature":return new String[]{"Celsius","Fahrenheit","Kelvin"};case "speed":return new String[]{"m/s","km/h","mph","knot"};case "fuel":return new String[]{"km/L","L/100 km","mpg (US)"};case "currency":return new String[]{"INR","USD","EUR","GBP","JPY","AED","CAD","AUD"};case "cooking":return new String[]{"ml","litre","cup (240 ml)","tablespoon (15 ml)","teaspoon (5 ml)","gram","kilogram","ounce"};case "area":return new String[]{"m²","km²","ft²","acre","hectare"};case "volume":return new String[]{"litre","millilitre","m³","US gallon","cup"};case "prefix":return new String[]{"base","kilo","mega","giga","milli","micro","nano"};case "energy":return new String[]{"kcal (food Calorie)","calorie","joule","kilojoule"};case "land":return new String[]{"m²","ft²","acre","hectare","guntha","bigha (West Bengal)"};case "gold":return new String[]{"gram","milligram","kilogram","tola","troy ounce"};case "time":return new String[]{"second","minute","hour","day","week"};case "storage":return new String[]{"byte","KB","MB","GB","TB","bit"};default:return new String[]{"unit","unit"};}
    }
    public static Result calculate(String id,String[] s,int baseFrom,int baseTo,int unitFrom,int unitTo,boolean degrees){
        return calculate(id,s,baseFrom,baseTo,unitFrom,unitTo,degrees?"DEG":"RAD");
    }
    public static Result calculate(String id,String[] s,int baseFrom,int baseTo,int unitFrom,int unitTo,String angleMode){
        switch(id){
            case "simple": return expression(s[0],false,angleMode);
            case "scientific": return expression(s[0],true,angleMode);
            case "bmi": {double x=n(s,0);double h;if(s.length>3&&s[3].equals("ft")){double feet=n(s,1),inches=opt(s,2,0);if(feet<0||inches<0)bad("Height cannot be negative.");h=(feet*12+inches)*0.0254;}else{h=n(s,1)/100;}if(x<=0||h<=0)bad("Weight and height must be greater than zero.");double v=x/(h*h);String cat=v<18.5?"Underweight":v<25?"Normal weight":v<30?"Overweight":"Obesity range";return r("BMI",fmt(v)+" — "+cat);}
            case "water": {double age=n(s,0),w=n(s,1),adj=opt(s,2,0);if(age<1||age>120||w<=0||adj<0)bad("Enter an age from 1 to 120, positive weight, and a non-negative activity adjustment.");double ml=Math.max(0,w*35+adj);return r("Estimated daily intake",fmt(ml)+" ml ("+fmt(ml/1000)+" L). General estimate only; health needs vary.");}
            case "percentage": {BigDecimal a=bd(s,0),b=bd(s,1);String op=s!=null&&s.length>2&&s[2]!=null?s[2]:"of";if(op.equals("as")){if(b.compareTo(BigDecimal.ZERO)==0)bad("Base value must be non-zero.");BigDecimal pct=a.multiply(BigDecimal.valueOf(100)).divide(b,12,RoundingMode.HALF_UP);return r("Percentage",fmt(a.doubleValue())+" is "+fmt(pct.doubleValue())+"% of "+fmt(b.doubleValue()));}if(op.equals("increase"))return r("Increased value",fmt(b.multiply(BigDecimal.ONE.add(a.movePointLeft(2))).doubleValue()));if(op.equals("decrease"))return r("Decreased value",fmt(b.multiply(BigDecimal.ONE.subtract(a.movePointLeft(2))).doubleValue()));return r("Percentage",fmt(a.doubleValue())+"% of "+fmt(b.doubleValue())+" = "+fmt(a.multiply(b).movePointLeft(2).doubleValue()));}
            case "hcf_lcm": {long a=integer(s,0),b=integer(s,1);if(a==Long.MIN_VALUE||b==Long.MIN_VALUE)bad("Values are outside the supported whole-number range.");long absA=Math.abs(a),absB=Math.abs(b);long g=gcd(absA,absB);if(g==0)bad("At least one number must be non-zero.");long lcm;try{lcm=Math.multiplyExact(absA/g,absB);}catch(ArithmeticException ex){bad("LCM is too large to represent.");return r("","");}return r("HCF / LCM",g+" / "+lcm);}
            case "prime": {long x=integer(s,0);if(x>1000000000000L)bad("Prime checks are supported up to 1,000,000,000,000.");if(x<2)return r("Result",x+" is not prime.");for(long i=2;i*i<=x;i++)if(x%i==0)return r("Result",x+" is not prime.");return r("Result",x+" is prime.");}
            case "number_base": {String x=s==null||s.length==0||s[0]==null?"":s[0].trim();if(x.isEmpty())bad("Enter a number to convert.");if(baseFrom!=2&&baseFrom!=8&&baseFrom!=10&&baseFrom!=16)bad("Select a valid number base.");int start=(x.startsWith("-")||x.startsWith("+"))?1:0;if(start==x.length())bad("Enter a valid value for the selected number base.");for(int i=start;i<x.length();i++){char ch=x.charAt(i);if(ch>127||Character.digit(ch,baseFrom)<0)bad("Enter a valid value for the selected number base.");}try{BigInteger value=new BigInteger(x,baseFrom);return r("Converted values","Binary: "+value.toString(2)+"\nDecimal: "+value+"\nOctal: "+value.toString(8)+"\nHex: "+value.toString(16).toUpperCase(Locale.ROOT));}catch(NumberFormatException ex){bad("Enter a valid value for the selected number base.");return r("","");} }
            case "npr_ncr": {long nl=integer(s,0),ql=integer(s,1);if(nl<0||ql<0||ql>nl||nl>170)bad("Use 0 ≤ r ≤ n ≤ 170.");int n=(int)nl,q=(int)ql;int k=Math.min(q,n-q);BigInteger c=BigInteger.ONE;for(int i=1;i<=k;i++)c=c.multiply(BigInteger.valueOf(n-k+i)).divide(BigInteger.valueOf(i));BigInteger p=BigInteger.ONE;for(int i=0;i<q;i++)p=p.multiply(BigInteger.valueOf(n-i));return r("nCr / nPr",fmt(c)+" / "+fmt(p));}
            case "probability": {double a=n(s,0),b=n(s,1);if(a<0||a>1||b<0||b>1)bad("Probabilities must be between 0 and 1.");return r("Independent events","P(A ∪ B) = P(A) + P(B) − P(A)P(B) = "+fmt(a+b-a*b)+"\nP(A ∩ B) = P(A)P(B) = "+fmt(a*b));}
            case "statistics": return statisticsFromInput(s==null||s.length==0?null:s[0]);
            case "matrix": return matrix(s[0],s.length>1?s[1]:"",s.length>2?s[2]:"+");
            case "sgpa": {if(s==null||s.length==0||s[0]==null||s[0].trim().isEmpty())bad("Enter at least one semester SGPA.");String[] z=s[0].split(",",-1);double sum=0;double[] grades=new double[z.length];for(int i=0;i<z.length;i++){grades[i]=n(new String[]{z[i]},0);if(grades[i]<0||grades[i]>10)bad("Each SGPA must be between 0 and 10.");sum+=grades[i];}if(s.length>1&&s[1]!=null&&!s[1].trim().isEmpty()){String[]c=s[1].split(",",-1);if(c.length!=z.length)bad("Enter one credit value for each semester SGPA.");double weighted=0,total=0;for(int i=0;i<z.length;i++){double credit=n(new String[]{c[i]},0);if(credit<=0)bad("Semester credits must be positive.");weighted+=grades[i]*credit;total+=credit;}return r("Credit-weighted CGPA",fmt(weighted/total)+"\nWeighted by the credits you entered.");}return r("Arithmetic CGPA",fmt(sum/z.length)+"\nEqual semester weighting.");}
            case "cgpa_percent": {double cgpa=n(s,0),multiplier=opt(s,1,9.5);if(cgpa<0||cgpa>10||multiplier<=0)bad("CGPA must be 0–10 and the multiplier must be positive.");return r("Estimated percentage",fmt(cgpa*multiplier)+"%\nUses the selected multiplier; university rules vary.");}
            case "percent_cgpa": {double percent=n(s,0),k=opt(s,1,9.5);if(percent<0||percent>100||k<=0)bad("Percentage must be 0–100 and the multiplier must be positive.");return r("Estimated CGPA",fmt(percent/k)+"\nUses the selected multiplier; university rules vary.");}
            case "age": {String birthIso=s==null||s.length==0?null:s[0];Calendar todayCal=Calendar.getInstance();String todayIso=String.format(Locale.US,"%04d-%02d-%02d",todayCal.get(Calendar.YEAR),todayCal.get(Calendar.MONTH)+1,todayCal.get(Calendar.DAY_OF_MONTH));return ageAsOf(birthIso,todayIso);}
            case "days": {Date a=date(s[0]),b=date(s[1]);long d=daysBetween(a,b);if(s.length>2&&s[2].equals("inclusive"))d++;return r("Days between dates",d+" days"+(s.length>2&&s[2].equals("inclusive")?" (inclusive)":" (exclusive)"));}
            case "simple_interest": {java.math.BigDecimal p=bd(s,0),rate=bd(s,1),years=bd(s,2);if(p.signum()<0||rate.signum()<0||years.signum()<0)bad("Principal, rate, and duration cannot be negative.");java.math.BigDecimal i=p.multiply(rate).multiply(years).divide(java.math.BigDecimal.valueOf(100),10,java.math.RoundingMode.HALF_UP);return r("Interest / total",fmt(i.doubleValue())+" / "+fmt(p.add(i).doubleValue()));}
            case "compound_interest": return interestMaturity(s,false);
            case "fd_rd": return interestMaturity(s,true);
            case "emi": return emi(s);
            case "loan": return loanEligibility(s);
            case "gst": {java.math.BigDecimal amt=bd(s,0),ratePct=bd(s,1);if(amt.signum()<0)bad("Amount cannot be negative.");if(ratePct.signum()<0||ratePct.compareTo(java.math.BigDecimal.valueOf(100))>0)bad("GST rate must be between 0 and 100%.");java.math.BigDecimal rate=ratePct.movePointLeft(2);if(s.length>2&&s[2].equals("remove")){java.math.BigDecimal denom=java.math.BigDecimal.ONE.add(rate);if(denom.compareTo(java.math.BigDecimal.ZERO)==0)bad("GST rate cannot be -100% when removing tax.");java.math.BigDecimal base=amt.divide(denom,10,java.math.RoundingMode.HALF_UP);java.math.BigDecimal tax=amt.subtract(base);return r("Base / GST included",fmt(base.doubleValue())+" / "+fmt(tax.doubleValue())+" (total "+fmt(amt.doubleValue())+")");}java.math.BigDecimal tax=amt.multiply(rate);return r("Base / GST / total",fmt(amt.doubleValue())+" / "+fmt(tax.doubleValue())+" / "+fmt(amt.add(tax).doubleValue()));}
            case "discount": {double a=n(s,0);if(a<0)bad("Original price cannot be negative.");double d;if(s!=null&&s.length>2&&"amount".equals(s[2])){d=n(s,1);if(d<0||d>a)bad("Discount must be between zero and the original price.");}else{double pct=n(s,1);if(pct<0||pct>100)bad("Discount percentage must be between 0 and 100%.");d=a*pct/100.0;}return r("Savings / final price",fmt(d)+" / "+fmt(a-d));}
            case "profit_loss": {double cp=n(s,0),sp=n(s,1),d=sp-cp;if(cp<0||sp<0)bad("Cost and selling prices cannot be negative.");if(cp==0)bad("Cost price must be non-zero.");return r(d>=0?"Profit":"Loss",fmt(Math.abs(d))+" ("+fmt(Math.abs(d)/cp*100)+"%)");}
            case "salary": {double base=n(s,0),allowances=opt(s,1,0),ded=opt(s,2,0);if(base<0||allowances<0||ded<0)bad("Salary, allowances, and deductions cannot be negative.");double gross=base+allowances;if(ded>gross)bad("Deductions cannot exceed gross salary.");return r("Gross / deductions / net",fmt(gross)+" / "+fmt(ded)+" / "+fmt(gross-ded)+"\nEstimate only; not a tax calculation.");}
            case "savings": {BigDecimal target=bd(s,0),current=bd(s,1),monthly=bd(s,2);if(target.signum()<0||current.signum()<0)bad("Target and current savings cannot be negative.");if(monthly.signum()<=0)bad("Monthly saving must be positive.");BigDecimal remaining=target.subtract(current).max(BigDecimal.ZERO);BigDecimal months=remaining.divide(monthly,0,RoundingMode.CEILING);long monthCount;try{monthCount=months.longValueExact();}catch(ArithmeticException ex){bad("Estimated duration is too large to represent.");return r("","");}return r("Remaining / time",fmt(remaining.doubleValue())+"; about "+monthCount+" months.");}
            case "sip": {double p=n(s,0),years=n(s,2),m=years*12,r=n(s,1)/1200;if(p<0||years<0||r<-.01)bad("Investment and duration must be non-negative; return must be above −12% per year.");double fv=r==0?p*m:p*Math.expm1(m*Math.log1p(r))/r*(1+r);return r("Invested / returns / value",fmt(p*m)+" / "+fmt(fv-p*m)+" / "+fmt(fv)+"\nAssumes monthly deposits at the start of each month; returns are not guaranteed.");}
            case "tip_split": {double amt=n(s,0),tipPct=opt(s,1,0),people=n(s,2);if(amt<0||tipPct<0||people<1||people!=Math.rint(people))bad("Enter a non-negative bill and tip, and a whole number of people.");double tip=amt*tipPct/100;return r("Total / each",fmt(amt+tip)+" / "+fmt((amt+tip)/people)+"\nTip amount: "+fmt(tip));}
            case "electric_bill": {double kwh=n(s,0),tariff=n(s,1);if(kwh<0||tariff<0)bad("Consumption and tariff cannot be negative.");return r("Estimated bill",fmt(kwh*tariff)+" (tariff estimate; provider fees may differ).");}
            case "electric_use": {double watts=n(s,0),count=n(s,1),hours=n(s,2),days=n(s,3),tariff=n(s,4);if(watts<0||count<0||count!=Math.rint(count)||hours<0||hours>24||days<0||days!=Math.rint(days)||tariff<0)bad("Use non-negative power and tariff, a whole appliance count and day count, and 0–24 usage hours.");double kwh=watts*count*hours*days/1000;return r("Energy / estimated cost",fmt(kwh)+" kWh / "+fmt(kwh*tariff));}
            case "mileage": {double d=n(s,0),l=n(s,1),price=n(s,2);if(price<0)bad("Fuel price cannot be negative.");if(d<=0||l<=0)bad("Distance and fuel used must be positive.");return r("Mileage / fuel cost",fmt(d/l)+" km/L · "+fmt(l*price)+" total fuel cost · "+fmt(l*price/d*100)+" per 100 km");}
            case "formula": {double a=n(s,0),b=n(s,1);String op=s!=null&&s.length>2&&s[2]!=null?s[2]:"Rectangle area";if(a<0||b<0)bad("Lengths, mass, and distance cannot be negative.");switch(op){case "Rectangle area":return r("A = length × width",fmt(a*b));case "Triangle area":return r("A = ½ × base × height",fmt(.5*a*b));case "Hypotenuse":return r("c = √(a² + b²)",fmt(Math.hypot(a,b)));case "Speed":if(b==0)bad("Time must be non-zero.");return r("Speed = distance / time",fmt(a/b));case "Density":if(b==0)bad("Volume must be non-zero.");return r("Density = mass / volume",fmt(a/b));default:bad("Choose a formula.");return r(""," ");}}
            case "shared_expenses": {if(s==null||s.length<3||s[0]==null||s[2]==null)bad("Enter participants, amount, and payer.");String[] rawPeople=s[0].split(",",-1);java.util.List<String> people=new java.util.ArrayList<>();for(String raw:rawPeople){String name=raw.trim();if(name.isEmpty())bad("Participant names cannot be empty.");for(String existing:people)if(existing.equalsIgnoreCase(name))bad("Participant names must be unique.");people.add(name);}if(people.size()<2)bad("Enter at least two participants separated by commas.");double amount=n(s,1);if(amount<0)bad("Expense cannot be negative.");String payer=s[2].trim();StringBuilder out=new StringBuilder("Fair share: ").append(fmt(amount/people.size())).append(" each\n");boolean found=false;for(String person:people)if(person.equalsIgnoreCase(payer))found=true;if(!found)bad("Payer must match a participant name.");out.append(payer).append(" paid ").append(fmt(amount)).append("; suggested equal settlement is ");for(String person:people)if(!person.equalsIgnoreCase(payer))out.append(person).append(" → ").append(payer).append(": ").append(fmt(amount/people.size())).append("; ");return r("Expense split",out.toString());}
            case "large_number": {double v=n(s,0),a=Math.abs(v);StringBuilder out=new StringBuilder(fmt(v));double[]scale={1e3,1e5,1e6,1e7,1e9};String[]names={"thousand","lakh","million","crore","billion"};for(int i=0;i<scale.length;i++)out.append("\n").append(names[i]).append(": ").append(fmt(v/scale[i]));return r("Readable scales",out.toString());}
            default: return convert(id,s,unitFrom,unitTo);
        }
    }
    private static double durationInMonths(String[] values,int valueIndex,int unitIndex,String calculator){
        double duration=n(values,valueIndex);
        if(duration<=0)bad(calculator+" duration must be greater than zero.");
        String unit=values!=null&&unitIndex<values.length&&values[unitIndex]!=null
                ?values[unitIndex].trim().toLowerCase(Locale.ROOT):"months";
        double months;
        if(unit.isEmpty()||unit.equals("month")||unit.equals("months")||unit.equals("by months"))months=duration;
        else if(unit.equals("year")||unit.equals("years")||unit.equals("by years"))months=duration*12;
        else{bad("Choose By Months or By Years for the duration.");return 0;}
        if(!Double.isFinite(months)||months<=0)bad(calculator+" duration is outside the supported range.");
        if(months!=Math.rint(months))bad(calculator+" duration must convert to a whole number of monthly instalments.");
        return months;
    }
    private static Result emi(String[] values){
        double principal=n(values,0),annualRate=n(values,1);
        double months=durationInMonths(values,2,3,"Loan");
        if(principal<=0)bad("Loan amount must be greater than zero.");
        if(annualRate<0)bad("Annual interest rate cannot be negative.");
        double monthlyRate=annualRate/1200.0;
        double payment;
        if(monthlyRate==0)payment=principal/months;
        else{
            double denominator=-Math.expm1(-months*Math.log1p(monthlyRate));
            payment=principal*monthlyRate/denominator;
        }
        double repayment=payment*months;
        return r("Monthly EMI",fmt(payment)+"\nTotal interest: "+fmt(Math.max(0,repayment-principal))+"\nTotal repayment: "+fmt(repayment));
    }
    private static Result loanEligibility(String[] values){
        double income=n(values,0),obligations=n(values,1),annualRate=n(values,2);
        double months=durationInMonths(values,3,5,"Loan");
        double sharePercent=opt(values,4,40);
        if(income<0||obligations<0)bad("Monthly income and existing payments cannot be negative.");
        if(annualRate<0)bad("Annual interest rate cannot be negative.");
        if(sharePercent<0||sharePercent>100)bad("Maximum EMI share must be between 0 and 100%.");
        double eligibleEmi=Math.max(0,income*sharePercent/100.0-obligations);
        double monthlyRate=annualRate/1200.0;
        double principal;
        if(monthlyRate==0)principal=eligibleEmi*months;
        else principal=eligibleEmi*(-Math.expm1(-months*Math.log1p(monthlyRate)))/monthlyRate;
        return r("Estimated eligibility",fmt(eligibleEmi)+" eligible monthly EMI\nEstimated eligible loan amount: "+fmt(principal)+"\nUses a "+fmt(sharePercent)+"% maximum EMI share; lender rules vary.");
    }
    private static Result interestMaturity(String[] values,boolean fdRd){
        double deposit=n(values,0),annualRate=n(values,1),years=n(values,2),compounds=opt(values,3,12);
        if(deposit<0||annualRate<0||years<0)bad("Deposit, interest rate, and tenure cannot be negative.");
        if(compounds<=0||compounds!=Math.rint(compounds))bad("Compounding frequency must be a positive whole number per year.");
        if(fdRd&&(deposit<=0||years<=0))bad("Deposit amount and tenure must be greater than zero.");
        double rate=annualRate/100.0;
        boolean recurring=fdRd&&values.length>4&&"rd".equals(values[4]);
        if(recurring){
            double months=years*12;
            if(!Double.isFinite(months)||months<=0||months!=Math.rint(months))
                bad("RD tenure must correspond to a whole number of monthly deposits.");
            double monthlyRate=rate==0?0:Math.expm1((compounds/12.0)*Math.log1p(rate/compounds));
            double totalDeposits=deposit*months;
            double maturity=monthlyRate==0?totalDeposits:deposit*Math.expm1(months*Math.log1p(monthlyRate))/monthlyRate;
            return r("Recurring deposit maturity","Total deposits: "+fmt(totalDeposits)+"\nInterest earned: "+fmt(maturity-totalDeposits)+"\nMaturity amount: "+fmt(maturity)+"\nAssumes equal monthly deposits at month-end; monthly growth is equivalent to "+fmt(compounds)+" compounding periods per year.");
        }
        double maturity=deposit*Math.pow(1+rate/compounds,compounds*years);
        String summary=fdRd?"Fixed deposit maturity":"Interest / maturity";
        return r(summary,"Total invested (principal): "+fmt(deposit)+"\nInterest earned: "+fmt(maturity-deposit)+"\nMaturity amount: "+fmt(maturity)+"\nCompounded "+fmt(compounds)+" times per year for "+fmt(years)+" years.");
    }
    private static Result convert(String id,String[] s,int from,int to){double x=n(s,0);String[] u=units(id);if(from<0||to<0||from>=u.length||to>=u.length)bad("Select valid units.");if(id.equals("currency")&&x<0)bad("Currency amount cannot be negative.");if(!id.equals("temperature")&&!id.equals("prefix")&&x<0)bad("This conversion requires a non-negative value.");double a=x;
        switch(id){case "temperature": a=tempToC(x,from);if(a< -273.15)bad("Temperature cannot be below absolute zero.");double tout=tempFromC(a,to);if(to==2&&tout<0)bad("Kelvin cannot be negative.");return r("Converted value",fmt(tout)+" "+u[to]);case "fuel":a=fuelToBase(x,from);return r("Converted value",fmt(fuelFromBase(a,to))+" "+u[to]);case "currency": {if(from==to)return r("Manual conversion",fmt(x)+" "+u[to]+" (same currency; no exchange rate needed).");if(s.length<2||s[1]==null||s[1].trim().isEmpty())bad("Enter the target-currency amount received for one unit of the source currency.");double rate=n(s,1);if(rate<=0)bad("Manual exchange rate must be greater than zero.");return r("Manual conversion",fmt(x*rate)+" "+u[to]+" (from "+u[from]+"). Rate is target units per 1 source unit; entered by you, not live.");}case "cooking":if(from<5&&to<5)return r("Converted value",fmt(x*volumeMl(1,from)/volumeMl(1,to))+" "+u[to]);if(from>=5&&to>=5)return r("Converted value",fmt(massGram(x,from)/massGram(1,to))+" "+u[to]);if((from>=5)!=(to>=5)){double density=opt(s,1,0);if(density<=0)bad("Enter ingredient density in g/ml for mass-to-volume conversion.");if(from<5){double ml=x*volumeMl(1,from);double grams=ml*density;return r("Converted value",fmt(to==5?grams:to==6?grams/1000:grams/28.349523125)+" "+u[to]);}double grams=massGram(x,from);double ml=grams/density;return r("Converted value",fmt(ml/volumeMl(1,to))+" "+u[to]);}return r("Converted value",fmt(x*factor(id,from)/factor(id,to))+" "+u[to]);default:return r("Converted value",fmt(x*factor(id,from)/factor(id,to))+" "+u[to]);}
    }
    private static double factor(String id,int i){switch(id){case "length":{double[]a={1,1000,.01,.001,1609.344,.9144,.3048,.0254};return a[i];}case "weight":{double[]a={1000,1,.001,453.59237,28.349523125,1e6};return a[i];}case "speed":{double[]a={1,1/3.6,0.44704,1852.0/3600.0};return a[i];}case "area":{double[]a={1,1e6,.09290304,4046.8564224,10000};return a[i];}case "volume":{double[]a={1,0.001,1000,3.785411784,0.2365882365};return a[i];}case "prefix":{double[]a={1,1e3,1e6,1e9,1e-3,1e-6,1e-9};return a[i];}case "energy":{double[]a={4184,4.184,1,1000};return a[i];}case "land":{double[]a={1,.09290304,4046.8564224,10000,101.17141056,1337.803776};return a[i];}case "gold":{double[]a={1,.001,1000,11.6638038,31.1034768};return a[i];}case "time":{double[]a={1,60,3600,86400,604800};return a[i];}case "storage":{double[]a={1,1024,1048576,1073741824,1099511627776.0,.125};return a[i];}default:return 1;}}
    private static double volumeMl(int ignored,int unit){double[]x={1,1000,240,15,5,1,1000,28.349523125};return x[unit];}private static double massGram(double x,int i){switch(i){case 5:return x;case 6:return x*1000;case 7:return x*28.349523125;default:return x;}}
    private static double tempToC(double x,int i){return i==0?x:i==1?(x-32)*5/9:x-273.15;}private static double tempFromC(double x,int i){return i==0?x:i==1?x*9/5+32:x+273.15;}
    private static double fuelToBase(double x,int i){if(x<=0)bad("Fuel efficiency must be positive.");double mpgFactor=3.785411784/1.609344;return i==0?x:i==1?100/x:x/mpgFactor;}private static double fuelFromBase(double kmL,int i){double mpgFactor=3.785411784/1.609344;return i==0?kmL:i==1?100/kmL:kmL*mpgFactor;}
    private static Result statisticsFromInput(String input){
        if(input==null||input.trim().isEmpty())bad("Enter at least one valid number, separated by commas or spaces.");
        String values=input.trim();
        if(values.startsWith(",")||values.endsWith(",")||values.matches("(?s).*?,\\s*,.*"))bad("Separate numbers with commas or spaces; remove empty comma-separated values.");
        String[] tokens=values.split("[,\\s]+");
        double[] numbers=new double[tokens.length];
        for(int i=0;i<tokens.length;i++){
            try{numbers[i]=Double.parseDouble(tokens[i]);if(numbers[i]==0.0)numbers[i]=0.0;}
            catch(NumberFormatException ex){bad("Enter valid numbers separated by commas or spaces.");}
            if(!Double.isFinite(numbers[i]))bad("Enter finite numbers separated by commas or spaces.");
        }
        return statistics(numbers);
    }
    private static Result statistics(double[] a){
        java.util.Arrays.sort(a);
        double sum=0;for(double x:a)sum+=x;
        double mean=sum/a.length;
        double median=a.length%2==0?a[a.length/2-1]/2+a[a.length/2]/2:a[a.length/2];
        double variance=0;for(double x:a)variance+=(x-mean)*(x-mean);variance/=a.length;
        java.util.Map<Double,Integer> counts=new java.util.TreeMap<>();
        for(double x:a)counts.put(x,counts.getOrDefault(x,0)+1);
        int maxCount=0;for(int count:counts.values())maxCount=Math.max(maxCount,count);
        StringBuilder modes=new StringBuilder();
        if(maxCount>1)for(java.util.Map.Entry<Double,Integer> entry:counts.entrySet())if(entry.getValue()==maxCount){if(modes.length()>0)modes.append(", ");modes.append(fmt(entry.getKey()));}
        String mode=maxCount==1?"No mode":modes.toString();
        String values="Mean: "+fmt(mean)+"\nMedian: "+fmt(median)+"\nMode: "+mode
                +"\nRange: "+fmt(a[a.length-1]-a[0])+"\nPopulation variance: "+fmt(variance)
                +"\nPopulation standard deviation: "+fmt(Math.sqrt(variance))+"\nSum: "+fmt(sum)+"\nCount: "+a.length;
        return r("Statistical results",values);
    }
    private static Result matrix(String one,String two,String op){
        double[][] a=parseMatrix(one,"Matrix A");
        if("det".equals(op)){
            if(a.length!=a[0].length)bad("Determinant requires a square matrix.");
            if(a.length>6)bad("Determinants are supported up to 6×6.");
            return r("Determinant",fmt(determinant(a)));
        }
        double[][] b=parseMatrix(two,"Matrix B");
        if("×".equals(op)){
            if(a[0].length!=b.length)bad("Matrix multiplication requires columns in Matrix A to equal rows in Matrix B.");
            double[][] c=new double[a.length][b[0].length];
            for(int i=0;i<a.length;i++)for(int j=0;j<b[0].length;j++)for(int k=0;k<b.length;k++)c[i][j]+=a[i][k]*b[k][j];
            StringBuilder product=new StringBuilder();
            for(double[] row:c){for(int j=0;j<row.length;j++)product.append(fmt(row[j])).append(j+1==row.length?"":"  ");product.append('\n');}
            return r("A × B",product.toString());
        }
        if(!"+".equals(op)&&!"−".equals(op))bad("Choose a supported matrix operation.");
        if(a.length!=b.length||a[0].length!=b[0].length)bad("Matrix dimensions must match for addition or subtraction.");
        StringBuilder sum=new StringBuilder();
        for(int i=0;i<a.length;i++){
            for(int j=0;j<a[i].length;j++)sum.append(fmt(a[i][j]+("−".equals(op)?-b[i][j]:b[i][j]))).append(j+1==a[i].length?"":"  ");
            sum.append('\n');
        }
        return r("A "+op+" B",sum.toString());
    }    private static double determinant(double[][]a){if(a.length==1)return a[0][0];double out=0;for(int c=0;c<a.length;c++){double[][]m=new double[a.length-1][a.length-1];for(int i=1;i<a.length;i++){int k=0;for(int j=0;j<a.length;j++)if(j!=c)m[i-1][k++]=a[i][j];}out+=(c%2==0?1:-1)*a[0][c]*determinant(m);}return out;}
    static double[][] parseMatrix(String input){return parseMatrix(input,"Matrix");}
    private static double[][] parseMatrix(String input,String label){
        if(input==null||input.trim().isEmpty())bad("Enter "+label+" values. Separate columns with commas or spaces and rows with semicolons (for example, 1,2;3,4).");
        String[] rows=input.split(";",-1);
        double[][] matrix=new double[rows.length][];
        for(int rowIndex=0;rowIndex<rows.length;rowIndex++){
            String row=rows[rowIndex].trim();
            if(row.isEmpty())bad(label+" has an empty row. Remove leading, repeated, or trailing semicolons.");
            String[] entries;
            if(row.indexOf(',')>=0){
                entries=row.split(",",-1);
                for(String entry:entries)if(entry.trim().matches(".*\\s+.*"))
                    bad("Use either commas or spaces between columns in each "+label+" row, not both.");
            }else entries=row.split("\\s+");
            matrix[rowIndex]=new double[entries.length];
            for(int column=0;column<entries.length;column++){
                String entry=entries[column].trim();
                if(entry.isEmpty())bad(label+" has an empty value. Remove leading, repeated, or trailing commas.");
                try{
                    double value=Double.parseDouble(entry);
                    if(!Double.isFinite(value))bad(label+" values must be finite numbers.");
                    matrix[rowIndex][column]=value;
                }catch(NumberFormatException ex){
                    bad("Invalid number in "+label+" at row "+(rowIndex+1)+", column "+(column+1)+". Use decimal numbers separated by commas or spaces.");
                }
            }
            if(rowIndex>0&&matrix[rowIndex].length!=matrix[0].length)
                bad(label+" row "+(rowIndex+1)+" has "+matrix[rowIndex].length+" column(s); every row must have "+matrix[0].length+".");
        }
        return matrix;
    }    public static Result expression(String s,boolean sci,boolean degrees){return expression(s,sci,degrees?"DEG":"RAD");}
    public static Result expression(String s,boolean sci,String angleMode){return r("Result",fmt(evaluateExpression(s,sci,angleMode)));}
    public static double evaluateExpression(String s,boolean sci,String angleMode){double value=new Expr(s,sci,angleMode).parse();if(!Double.isFinite(value))bad("Result is undefined.");return value;}
    private static double n(String[]s,int i){if(s==null||i>=s.length||s[i]==null||s[i].trim().isEmpty())bad("Enter all required values.");try{double x=Double.parseDouble(s[i].trim());if(!Double.isFinite(x))bad("Enter finite numbers.");return x;}catch(NumberFormatException e){bad("Enter valid numbers.");return 0;}}
    private static java.math.BigDecimal bd(String[]s,int i){if(s==null||i>=s.length||s[i]==null||s[i].trim().isEmpty())bad("Enter all required values.");try{return new java.math.BigDecimal(s[i].trim());}catch(NumberFormatException e){bad("Enter valid numbers.");return java.math.BigDecimal.ZERO;}}
    private static long integer(String[]s,int i){if(s==null||i>=s.length||s[i]==null||s[i].trim().isEmpty())bad("Enter all required values.");try{return new java.math.BigDecimal(s[i].trim()).longValueExact();}catch(NumberFormatException|ArithmeticException e){bad("Enter a whole number within the supported range.");return 0;}}private static double opt(String[]s,int i,double d){if(s==null||i>=s.length||s[i]==null||s[i].trim().isEmpty())return d;return n(s,i);}private static DecimalFormat decimalFormatter(){String pattern="#,##0"+(decimalPlaces==0?"":"."+new String(new char[decimalPlaces]).replace("\0","#"));return new DecimalFormat(pattern,DecimalFormatSymbols.getInstance(Locale.getDefault()));}private static String fmt(double d){if(!Double.isFinite(d))bad("Result is too large or undefined.");if(d==0.0||BigDecimal.valueOf(d).setScale(decimalPlaces,RoundingMode.HALF_EVEN).compareTo(BigDecimal.ZERO)==0)d=0.0;return decimalFormatter().format(d);}private static String fmt(BigInteger value){return decimalFormatter().format(value);}static Result ageAsOf(String birthIso,String todayIso){Date birthDate=date(birthIso);Date todayDate=date(todayIso);Calendar localBirth=Calendar.getInstance();localBirth.setTime(birthDate);String normalizedBirth=String.format(Locale.US,"%04d-%02d-%02d",localBirth.get(Calendar.YEAR),localBirth.get(Calendar.MONTH)+1,localBirth.get(Calendar.DAY_OF_MONTH));Calendar birthCal=AddedToolCalculations.parseDate(normalizedBirth);Calendar todayCal=AddedToolCalculations.parseDate(todayIso);if(birthCal.after(todayCal))bad("Birth date cannot be in the future.");AddedToolCalculations.DateDifference diff=AddedToolCalculations.ageDifference(normalizedBirth,todayIso);long totalDays=daysBetween(birthDate,todayDate);return r("Age",diff.years+" years, "+diff.months+" months, "+diff.days+" days · "+totalDays+" total days");}private static Result r(String a,String b){return new Result(a,b);}private static void bad(String s){throw new IllegalArgumentException(s);}private static long gcd(long a,long b){while(b!=0){long t=a%b;a=b;b=t;}return a;}private static long daysBetween(Date a,Date b){java.util.TimeZone zone=java.util.TimeZone.getDefault();long dayA=Math.floorDiv(a.getTime()+zone.getOffset(a.getTime()),86400000L);long dayB=Math.floorDiv(b.getTime()+zone.getOffset(b.getTime()),86400000L);return Math.abs(dayB-dayA);}
    private static Date date(String s){try{if(s==null||s.trim().isEmpty())bad("Choose a date first.");SimpleDateFormat f=new SimpleDateFormat("yyyy-MM-dd",Locale.US);f.setLenient(false);String value=s.trim();java.text.ParsePosition position=new java.text.ParsePosition(0);Date d=f.parse(value,position);if(d==null||position.getIndex()!=value.length())bad("Use a valid date in yyyy-MM-dd format.");return d;}catch(IllegalArgumentException e){throw e;}catch(Exception e){bad("Use a valid date in yyyy-MM-dd format.");return new Date();}}
    private static final class Expr {
        private final String s;
        private final boolean sci;
        private final String angleMode;
        private int p;

        Expr(String source, boolean scientific, String selectedAngleMode) {
            if(source==null)bad("Enter an expression.");
            s=source.replace("×","*").replace("÷","/").replace("−","-").replace("π","pi");
            sci=scientific;
            angleMode=selectedAngleMode==null?"DEG":selectedAngleMode.toUpperCase(Locale.ROOT);
            if(!angleMode.equals("DEG")&&!angleMode.equals("RAD")&&!angleMode.equals("GRAD"))bad("Choose DEG, RAD, or GRAD.");
        }

        double parse() {
            double value=add();
            skip();
            if(p<s.length())bad("Unexpected input near: "+s.substring(p));
            return value;
        }

        private double add() {
            double value=multiply();
            while(true){
                skip();
                if(take('+'))value+=multiply();
                else if(take('-'))value-=multiply();
                else return value;
            }
        }

        private double multiply() {
            double value=unary();
            while(true){
                skip();
                if(take('*'))value*=unary();
                else if(take('/')){
                    double divisor=unary();
                    if(divisor==0)bad("Cannot divide by zero.");
                    value/=divisor;
                }else return value;
            }
        }

        private double power() {
            double value=postfix(atom());
            skip();
            if(take('^'))value=Math.pow(value,unary());
            return value;
        }

        private double unary() {
            skip();
            if(take('+'))return unary();
            if(take('-'))return -unary();
            return power();
        }

        private double postfix(double value) {
            while(true){
                if(take('%'))value/=100;
                else if(take('!')){
                    if(value<0||value>170||value!=Math.rint(value))bad("Factorial requires an integer from 0 to 170.");
                    double factorial=1;
                    for(int i=2;i<=value;i++)factorial*=i;
                    value=factorial;
                }else return value;
            }
        }

        private double atom() {
            skip();
            if(take('(')){
                double value=add();
                skip();
                if(!take(')'))bad("Missing closing parenthesis.");
                return value;
            }
            if(p>=s.length())bad("Enter an expression.");
            if(Character.isDigit(s.charAt(p))||s.charAt(p)=='.'){
                int start=p++;
                while(p<s.length()&&(Character.isDigit(s.charAt(p))||s.charAt(p)=='.'))p++;
                try{return Double.parseDouble(s.substring(start,p));}
                catch(NumberFormatException ex){bad("Enter a valid number.");return 0;}
            }
            int start=p;
            while(p<s.length()&&Character.isLetter(s.charAt(p)))p++;
            if(start==p)bad("Invalid expression.");
            String function=s.substring(start,p).toLowerCase(Locale.ROOT);
            if(function.equals("pi"))return Math.PI;
            if(function.equals("e"))return Math.E;
            if(!sci)bad("Use the scientific calculator for functions.");
            skip();
            if(!take('('))bad("Expected ( after "+function);
            double argument=add();
            if(!take(')'))bad("Missing closing parenthesis.");
            switch(function){
                case "sin":return exactSin(argument);
                case "cos":return exactCos(argument);
                case "tan":return exactTan(argument);
                case "asin":if(Math.abs(argument)>1)bad("Inverse sine requires a value from −1 to 1.");if(argument==0.5)return fromSpecialDeg(30.0);if(argument==-0.5)return fromSpecialDeg(-30.0);return fromRadians(Math.asin(argument));
                case "acos":if(Math.abs(argument)>1)bad("Inverse cosine requires a value from −1 to 1.");if(argument==0.5)return fromSpecialDeg(60.0);if(argument==-0.5)return fromSpecialDeg(120.0);return fromRadians(Math.acos(argument));
                case "atan":return fromRadians(Math.atan(argument));
                case "sqrt":if(argument<0)bad("Square root requires a non-negative value.");return Math.sqrt(argument);
                case "ln":if(argument<=0)bad("Natural logarithm requires a value greater than zero.");return Math.log(argument);
                case "log":if(argument<=0)bad("Logarithm requires a value greater than zero.");return Math.log10(argument);
                case "abs":return Math.abs(argument);
                default:bad("Unknown function: "+function);return 0;
            }
        }

        private double exactSin(double argument) {
            double deg=toNormalizedDegrees(argument);
            if(!Double.isNaN(deg)){
                if(deg==0.0||deg==180.0)return 0.0;
                if(deg==90.0)return 1.0;
                if(deg==270.0)return -1.0;
                if(deg==30.0||deg==150.0)return 0.5;
                if(deg==210.0||deg==330.0)return -0.5;
            }
            return Math.sin(toRadians(argument));
        }

        private double exactCos(double argument) {
            double deg=toNormalizedDegrees(argument);
            if(!Double.isNaN(deg)){
                if(deg==0.0)return 1.0;
                if(deg==90.0||deg==270.0)return 0.0;
                if(deg==180.0)return -1.0;
                if(deg==60.0||deg==300.0)return 0.5;
                if(deg==120.0||deg==240.0)return -0.5;
            }
            return Math.cos(toRadians(argument));
        }

        private double exactTan(double argument) {
            double deg=toNormalizedDegrees(argument);
            if(!Double.isNaN(deg)){
                if(deg==90.0||deg==270.0)bad("Tangent is undefined for this angle.");
                if(deg==0.0||deg==180.0)return 0.0;
                if(deg==45.0||deg==225.0)return 1.0;
                if(deg==135.0||deg==315.0)return -1.0;
            }
            double radians=toRadians(argument);
            if(Math.abs(Math.cos(radians))<1e-12)bad("Tangent is undefined for this angle.");
            return Math.tan(radians);
        }

        private double toNormalizedDegrees(double argument) {
            if(angleMode.equals("RAD"))return Double.NaN;
            double deg=angleMode.equals("GRAD")?argument*0.9:argument;
            if(!Double.isFinite(deg))return Double.NaN;
            double mod=deg%360.0;
            if(mod<0)mod+=360.0;
            if(mod==360.0)mod=0.0;
            return mod;
        }

        private double fromSpecialDeg(double deg) {
            if(angleMode.equals("DEG"))return deg;
            if(angleMode.equals("GRAD"))return deg*10.0/9.0;
            return Math.toRadians(deg);
        }

        private double toRadians(double value) {
            if(angleMode.equals("DEG"))return Math.toRadians(value);
            if(angleMode.equals("GRAD"))return value*Math.PI/200.0;
            return value;
        }

        private double fromRadians(double value) {
            if(angleMode.equals("DEG"))return Math.toDegrees(value);
            if(angleMode.equals("GRAD"))return value*200.0/Math.PI;
            return value;
        }

        private void skip(){while(p<s.length()&&Character.isWhitespace(s.charAt(p)))p++;}
        private boolean take(char value){skip();if(p<s.length()&&s.charAt(p)==value){p++;return true;}return false;}
    }
}
